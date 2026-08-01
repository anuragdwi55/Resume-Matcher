#!/usr/bin/env bash
# Day 1 Step 6 — API smoke test (requires server on :8081)
set -euo pipefail

BASE="${BASE_URL:-http://localhost:8081}"

echo "== Health =="
curl -sf "$BASE/api/health" | tee /tmp/jm-health.json
echo

echo "== Login demo user =="
LOGIN=$(curl -sf -X POST "$BASE/api/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@jobmatch.local","password":"password123"}')
echo "$LOGIN" | tee /tmp/jm-login.json
TOKEN=$(echo "$LOGIN" | python3 -c "import sys,json; print(json.load(sys.stdin)['accessToken'])")
AUTH="Authorization: Bearer $TOKEN"

echo
echo "== Me =="
curl -sf "$BASE/api/auth/me" -H "$AUTH"
echo

echo
echo "== List resumes =="
RESUMES=$(curl -sf "$BASE/api/resumes?page=0&size=5" -H "$AUTH")
echo "$RESUMES" | tee /tmp/jm-resumes.json
RESUME_ID=$(echo "$RESUMES" | python3 -c "import sys,json; print(json.load(sys.stdin)['content'][0]['id'])")

echo
echo "== List jobs =="
JOBS=$(curl -sf "$BASE/api/jobs?page=0&size=10" -H "$AUTH")
echo "$JOBS" | python3 -c "import sys,json; d=json.load(sys.stdin); print('jobs', d['totalElements']); print('first', d['content'][0]['id'], d['content'][0]['title'])"
JOB_ID=$(echo "$JOBS" | python3 -c "import sys,json; print(json.load(sys.stdin)['content'][0]['id'])")

echo
echo "== Match resume↔job =="
curl -sf -X POST "$BASE/api/match" -H "$AUTH" -H 'Content-Type: application/json' \
  -d "{\"resumeId\":$RESUME_ID,\"jobId\":$JOB_ID}" | tee /tmp/jm-match.json
echo

echo "== Match again (expect cacheHit=true) =="
curl -sf -X POST "$BASE/api/match" -H "$AUTH" -H 'Content-Type: application/json' \
  -d "{\"resumeId\":$RESUME_ID,\"jobId\":$JOB_ID}" | python3 -c "import sys,json; d=json.load(sys.stdin); print('cacheHit', d.get('cacheHit'), 'score', d.get('jaccardScore'))"

echo
echo "== Recommend jobs =="
curl -sf -X POST "$BASE/api/match/recommend-jobs" -H "$AUTH" -H 'Content-Type: application/json' \
  -d "{\"resumeId\":$RESUME_ID,\"topK\":5}" | python3 -c "import sys,json; d=json.load(sys.stdin); print('candidates', d['candidateCount'], 'strategy', d['strategy']); [print(f\"  {r['jaccardScore']:.4f} {r['title']}\") for r in d['results']]"

echo
echo "== Autocomplete =="
curl -sf "$BASE/api/search/autocomplete?q=spr&type=SKILL" -H "$AUTH"
echo

echo
echo "== Search jobs =="
curl -sf "$BASE/api/search?q=java,spring%20boot&target=JOB&mode=OR" -H "$AUTH" \
  | python3 -c "import sys,json; d=json.load(sys.stdin); print('hits', d['resultCount'], 'cacheHit', d['cacheHit'])"

echo
echo "== Related skills (BFS) =="
curl -sf "$BASE/api/skills/java/related?depth=2" -H "$AUTH"
echo

echo
echo "== Dashboard =="
curl -sf "$BASE/api/dashboard" -H "$AUTH" \
  | python3 -c "import sys,json; d=json.load(sys.stdin); print(d['fullName'], 'resumes', d['resumeCount'], 'jobs', d['totalJobCount'], 'avg', d.get('averageMatchScore'))"

echo
echo "== Cache stats =="
curl -sf "$BASE/api/match/cache-stats" -H "$AUTH"
echo
echo
echo "SMOKE TEST OK"
