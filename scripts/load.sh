#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="$ROOT_DIR/docker/docker-compose.yml"

MODE="full"
EXAMPLE_FILE_DEFAULT="$ROOT_DIR/example.json"
GENERATED_FILE="$ROOT_DIR/generated_example.json"
COUNT=""

if [[ $# -gt 0 ]]; then
  case "$1" in
    full|all)
      MODE="full"
      shift
      ;;
    search|fuzzy)
      MODE="search"
      shift
      ;;
    *)
      ;;
  esac
fi

# Next argument can be a count (number of random records) or a path to JSON
if [[ $# -gt 0 ]]; then
  if [[ "$1" =~ ^[0-9]+$ ]]; then
    COUNT="$1"
    shift
  fi
fi

EXAMPLE_FILE="${1:-$EXAMPLE_FILE_DEFAULT}"

# If COUNT is set, we will generate COUNT random records into GENERATED_FILE
if [[ -n "$COUNT" ]]; then
  EXAMPLE_FILE="$GENERATED_FILE"
fi

TOPIC="fcp-tm-ads-topic"
POSTGRES_SERVICE="postgres"
POSTGRES_USER="fcp_user"
POSTGRES_DB="fcp"
POSTGRES_TABLE="fcp_tm_ads_topic"
ES_INDEX="fcp-tm-ads-index"
ES_URL="http://localhost:9200"

generate_digits() {
  local length="$1"
  local result=""
  while [[ ${#result} -lt "$length" ]]; do
    # $RANDOM gives 0-32767, pad and take digits
    part="$(printf "%05d" $RANDOM)"
    result="${result}${part}"
  done
  echo "${result:0:$length}"
}

generate_arrangement_id() {
  # 10-digit numeric
  generate_digits 10
}

generate_party_id() {
  # 12-digit numeric for MainPartyId
  generate_digits 12
}

generate_other_system_party_id() {
  # 10-digit numeric for OtherSystemPartyId
  generate_digits 10
}

generate_date() {
  # Random-ish date between 2010-01-01 and 2025-01-01
  local year=$((2010 + RANDOM % 16))
  local month=$((1 + RANDOM % 12))
  local day=$((1 + RANDOM % 28 + 1))
  printf "%04d-%02d-%02d" "$year" "$month" "$day"
}

generate_tx_time() {
  # Now, minus up to 30 days, with random seconds
  local offset_days=$((RANDOM % 30))
  local offset_secs=$((RANDOM % 86400))
  date -u -d "-${offset_days} days -${offset_secs} seconds" +"%Y-%m-%d %H:%M:%S.000000"
}

generate_random_product() {
  # Simple product name generator; extend as needed
  local products=("BØRBØR" "VIRKRE" "SMAAKONTO" "BUSACC" "LOANPROD")
  local idx=$((RANDOM % ${#products[@]}))
  echo "${products[$idx]}"
}

generate_random_role() {
  local roles=("BENEFACTOR_VIEW" "POWER_OF_ATTORNEY" "ACCOUNT_OWNER" "JOINT_OWNER")
  local idx=$((RANDOM % ${#roles[@]}))
  echo "${roles[$idx]}"
}

generate_record_json() {
  local arrangementId="$1"
  local bbanPrefix
  bbanPrefix="$(generate_digits 4)"
  local bban="${bbanPrefix}${arrangementId}"
  local ibanCheck
  ibanCheck="$(printf "%02d" $((RANDOM % 97 + 1)))"
  local iban="DK${ibanCheck}2000${arrangementId}"
  local lban="${arrangementId}"
  local primaryAccountingUnit="105000${bbanPrefix}"

  local mainPartyId
  mainPartyId="$(generate_party_id)"
  local otherSystemPartyId
  otherSystemPartyId="$(generate_other_system_party_id)"
  local validFrom
  validFrom="$(generate_date)"
  local txTime
  txTime="$(generate_tx_time)"
  local product
  product="$(generate_random_product)"
  local role
  role="$(generate_random_role)"

  jq -n \
    --arg arr "$arrangementId" \
    --arg bban "$bban" \
    --arg iban "$iban" \
    --arg lban "$lban" \
    --arg pau "$primaryAccountingUnit" \
    --arg ospid "$otherSystemPartyId" \
    --arg mainPartyId "$mainPartyId" \
    --arg role "$role" \
    --arg fromDate "$validFrom" \
    --arg product "$product" \
    --arg txTime "$txTime" \
    '{
      Account: [
        {
          AlternateAccountIdId: [
            {AltAcctType: "BBAN", AltAcctId: $bban},
            {AltAcctType: "IBAN", AltAcctId: $iban},
            {AltAcctType: "LBAN", AltAcctId: $lban}
          ],
          GlobalKey_Account: null,
          CurrencyCode: "DKK",
          PrimaryAccountingUnit: $pau
        }
      ],
      Party: [
        {
          OtherSystemParty: [
            {
              OtherSystemPartyIdType: "BACKEND_PARTY_ID_UNIKUNDE",
              OtherSystemPartyId: $ospid,
              OtherSystemPartyIdCountry: "DENMARK"
            }
          ],
          GlobalKey_Party: null,
          MainPartyId: $mainPartyId,
          MainPartyRole: $role,
          ValidFromDate: $fromDate,
          ValidToDate: null
        }
      ],
      Product: [
        {
          GlobalKey_Product: null,
          Product: $product
        }
      ],
      Globalkey_Arrangement: null,
      ArrangementId: $arr,
      ArrangementLegId: null,
      OrigApplicationCode: "KKS",
      CountryCode: "DK",
      CoCode: null,
      CurrencyCode: "DKK",
      ArrStatus: "CURRENT",
      StartDate: null,
      OrigContractDate: null,
      MessageKey: "0",
      SchemaVersion: "V0_2",
      TransactionCreationTime: $txTime
    }'
}

generate_records_file() {
  local count="$1"
  local outFile="$2"
  echo "Generating $count random records into $outFile"
  {
    echo "["
    local i
    for ((i=1; i<=count; i++)); do
      local arrId
      arrId="$(generate_arrangement_id)"
      generate_record_json "$arrId"
      if [[ "$i" -lt "$count" ]]; then
        echo ","
      fi
    done
    echo "]"
  } > "$outFile"
}

if ! command -v jq >/dev/null 2>&1; then
  echo "jq is required to run this script." >&2
  exit 1
fi

# If COUNT is set, generate synthetic data file first
if [[ -n "$COUNT" ]]; then
  generate_records_file "$COUNT" "$EXAMPLE_FILE"
fi

if [[ ! -f "$EXAMPLE_FILE" ]]; then
  echo "Example JSON file not found: $EXAMPLE_FILE" >&2
  exit 1
fi

echo "Using docker compose file: $COMPOSE_FILE"
docker compose -f "$COMPOSE_FILE" ps >/dev/null

produce_message() {
  local payload="$1"
  docker compose -f "$COMPOSE_FILE" exec -T kafka kafka-console-producer \
    --bootstrap-server kafka:9092 \
    --topic "$TOPIC" <<<"$payload" >/dev/null
}

query_postgres() {
  local sql="$1"
  docker compose -f "$COMPOSE_FILE" exec -T "$POSTGRES_SERVICE" \
    psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Atc "$sql"
}

fetch_api_json() {
  local method="$1"
  local url="$2"
  local body="${3:-}"
  if [[ -n "$body" ]]; then
    curl -s -w "%{http_code}" -X "$method" "$url" \
      -H "Content-Type: application/json" \
      -d "$body"
  else
    curl -s -w "%{http_code}" -X "$method" "$url"
  fi
}

if [[ "$MODE" == "full" ]]; then

BUSINESS_KEYS=()
INDEX=0
while IFS= read -r row; do
  INDEX=$((INDEX + 1))
  alertId="$(jq -r '.ArrangementId' <<<"$row")"
  detectionId="$(jq -r '.Party[0].MainPartyId' <<<"$row")"
  if [[ -z "$alertId" || -z "$detectionId" || "$alertId" == "null" || "$detectionId" == "null" ]]; then
    echo "Skipping entry $INDEX due to missing ArrangementId/MainPartyId" >&2
    continue
  fi
  payload="$(jq -c --arg alertId "$alertId" --arg detectionId "$detectionId" \
    '. + {alertId: $alertId, detectionId: $detectionId}' <<<"$row")"
  businessKey="alertId=$alertId|detectionId=$detectionId"
  echo "Producing record $INDEX with businessKey $businessKey"
  produce_message "$payload"
  BUSINESS_KEYS+=("$businessKey")
done < <(jq -c '.[]' "$EXAMPLE_FILE")

echo "Waiting for ingestion to complete..."
sleep 60

echo "Checking records in Postgres..."
postgres_ok=true
for key in "${BUSINESS_KEYS[@]}"; do
  # businessKey format: alertId=...|detectionId=...
  alert_part="${key%%|*}"
  detection_part="${key##*|}"
  alert_value="${alert_part#alertId=}"
  detection_value="${detection_part#detectionId=}"

  result="$(query_postgres "SELECT business_key FROM ${POSTGRES_TABLE} WHERE business_key='${key}';")"
  if [[ -z "$result" ]]; then
    echo "❌ Missing business_key $key in Postgres"
    postgres_ok=false
  else
    echo "✅ Found $key in Postgres"
  fi
done
if [[ "$postgres_ok" != true ]]; then
  echo "Postgres verification failed; aborting further checks."
  exit 1
fi

echo "Listing records via universal-api:"
topic_response="$(fetch_api_json GET "http://localhost:8082/topics/$TOPIC/records?limit=50")"
topic_status="${topic_response: -3}"
topic_body="${topic_response::-3}"
if [[ "$topic_status" -ge 200 && "$topic_status" -lt 300 ]]; then
  echo "$topic_body" | jq '.records // []'
else
  echo "Failed to list records (HTTP $topic_status):"
  echo "$topic_body"
fi

for key in "${BUSINESS_KEYS[@]}"; do
  echo "Fetching record for $key"
  record_response="$(fetch_api_json GET "http://localhost:8082/topics/$TOPIC/records/$key")"
  record_status="${record_response: -3}"
  record_body="${record_response::-3}"
  if [[ "$record_status" -ge 200 && "$record_status" -lt 300 ]]; then
    echo "$record_body" | jq '.'
  else
    echo "Failed (HTTP $record_status): $record_body"
  fi
done

fi

echo "Running fuzzy search for ArrangementId fragment:"
sample_query="$(jq -r '.[0].ArrangementId' "$EXAMPLE_FILE" 2>/dev/null || echo "")"
if [[ -n "$sample_query" && "$sample_query" != "null" ]]; then
  echo "Sample fuzzy query (ArrangementId): $sample_query"
  encoded_query="$(printf '%s' "$sample_query" | jq -sRr @uri)"
  echo "Browser URL (if GET is supported by your API):"
  echo "  http://localhost:8082/search?query=$encoded_query"

  payload=$(jq -n --arg query "$sample_query" '{query: $query}')
  echo "Search request payload (copy to Swagger/Postman):"
  echo "$payload"

  echo "Executing POST http://localhost:8082/search ..."
  search_response="$(fetch_api_json POST "http://localhost:8082/search" "$payload")"
  search_status="${search_response: -3}"
  search_body="${search_response::-3}"
  if [[ "$search_status" -ge 200 && "$search_status" -lt 300 ]]; then
    echo "Search results:"
    echo "$search_body" | jq '.results // []'
  else
    echo "Search request failed (HTTP $search_status): $search_body"
  fi
else
  echo "No ArrangementId found for search sample; skipping search request."
fi

# In search-only mode we stop here and skip DB/Elasticsearch checks
if [[ "$MODE" == "search" ]]; then
  exit 0
fi

if [[ "$MODE" == "full" ]]; then
echo "Validating Elasticsearch documents..."

es_missing=false
for key in "${BUSINESS_KEYS[@]}"; do
  es_response="$(curl -s -w "%{http_code}" "$ES_URL/$ES_INDEX/_doc/$key")"
  es_status="${es_response: -3}"
  es_body="${es_response::-3}"
  if [[ "$es_status" -eq 200 ]]; then
    echo "✅ Elasticsearch document present for $key (version $(echo "$es_body" | jq '._version'))"
  else
    echo "❌ Elasticsearch document missing for $key (HTTP $es_status)"
    es_missing=true
  fi
done

if [[ "$es_missing" == true ]]; then
  echo "Elasticsearch verification failed."
  exit 1
fi

echo "All verifications passed 🎉"

fi
