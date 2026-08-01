# Job Match / Resume Matcher

Production-style full-stack learning project focused on **classic algorithms** (not ML):
inverted index, Jaccard similarity, Trie autocomplete, Top-K heap ranking, BFS skill graph, and caching.

**Backend (Day 1):** Java 17 · Spring Boot 3 · JWT · PostgreSQL · PDFBox  
**Frontend (Day 2–3):** React 18 · Vite · Tailwind · enterprise shell · PDF preview · match history

---

## Why this project is interview-friendly

You can explain for every major feature:

1. What the naive approach would be  
2. Why it is slow  
3. Which algorithm you used  
4. How complexity improved  
5. What tradeoffs you accepted  

---

## Quick start

### 1. Database

```bash
cd /path/to/Resume-Matcher
docker-compose up -d
# or: docker-compose up -d   (depending on your Docker install)
```

Postgres: `localhost:5432` · db/user/password: `jobmatch`

### 2. Backend

**Option A — quick start without Postgres (recommended right now)**

Your Postgres cluster is installed but **down**, and Docker isn’t available. Use the H2 local profile:

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

**Option B — real PostgreSQL (preferred for portfolio)**

Start your local Postgres, create DB/user, then run without a profile:

```bash
sudo pg_ctlcluster 18 main start
# or: sudo systemctl start postgresql

sudo -u postgres psql -c "CREATE USER jobmatch WITH PASSWORD 'jobmatch';"
sudo -u postgres psql -c "CREATE DATABASE jobmatch OWNER jobmatch;"

cd backend
mvn spring-boot:run
```

- API: http://localhost:8081  
- Swagger UI: http://localhost:8081/swagger-ui/index.html  
- OpenAPI JSON: http://localhost:8081/api-docs  

### 3. Demo login (seeded on first boot)

| Field | Value |
|-------|--------|
| Email | `demo@jobmatch.local` |
| Password | `password123` |

Also seeds: 1 demo resume, 6 sample jobs, ~30 skills + aliases + BFS edges.

### 4. Smoke test script

```bash
# with server running:
chmod +x scripts/smoke-test.sh
./scripts/smoke-test.sh
```

### 5. Frontend

```bash
cd frontend
npm install
npm run dev
```

- UI: http://localhost:5173  
- Vite proxies `/api` → `http://localhost:8081` (no CORS setup needed in dev)  
- Sign in with demo credentials above

**App shell:** dark navy sidebar · dense data tables · Match Studio · Match History · PDF preview-before-save

**Pages:** Dashboard · Resumes · Jobs · Match Studio · Match History · Skill Search

### 6. Unit tests

```bash
cd backend
mvn test
```

---

## Architecture

```
Controller → DTO → Service → Repository / Algorithm layer
                              ├── SkillTrie
                              ├── InvertedIndex
                              ├── JaccardSimilarity
                              ├── TopKSelector
                              ├── SkillGraph (BFS)
                              └── MatchCache (Caffeine)
```

Package layout: `controller`, `service`, `repository`, `entity`, `dto`, `algorithm`, `security`, `exception`, `config`.

---

## Algorithm complexity cheat sheet

| Feature | Brute force | Optimized | Time | Space |
|---------|-------------|-----------|------|-------|
| Autocomplete | Scan all terms `startsWith` | **Trie** | O(P+R) vs O(U·L) | O(total chars) |
| Skill search | Scan all N docs | **Inverted index** intersect/union | O(postings) vs O(N·S) | O(occurrences) |
| Match score | Nested string compares | **Jaccard** on HashSets | O(\|A\|+\|B\|) | O(\|A\|+\|B\|) |
| Top recommendations | Sort all O(N log N) | **Min-heap Top-K** | O(N log K) | O(K) |
| Related skills | All-pairs O(V²) | **BFS** depth d | O(V_d+E_d) | O(V+E) |
| Repeat match/search | Recompute always | **Caffeine cache** | O(1) hit | O(entries) |
| PDF ingest | Re-parse every match | Extract **once** at upload | O(pages) once | text size |

**Recommend-jobs pipeline:** cache → inverted-index candidate prune → Jaccard → Top-K → BFS related skills.

---

## Core API map

| Method | Path | Notes |
|--------|------|-------|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Returns JWT |
| GET | `/api/auth/me` | Protected |
| CRUD | `/api/resumes`, `/api/resumes/upload` | Text + PDF |
| CRUD | `/api/jobs`, `/api/jobs/upload` | Text + PDF |
| POST | `/api/match` | Single resume↔job + explanation |
| POST | `/api/match/recommend-jobs` | Top-K jobs |
| POST | `/api/match/recommend-resumes` | Top-K resumes |
| GET | `/api/match/history` | Past matches |
| GET | `/api/match/cache-stats` | Hit/miss demo |
| GET | `/api/search/autocomplete` | Trie |
| GET | `/api/search` | Inverted index + filters |
| GET | `/api/skills/{name}/related` | BFS |
| GET | `/api/dashboard` | Summary for UI |

Authorize in Swagger: click **Authorize** → `Bearer <token>`.

---

## Swagger smoke-test checklist

1. Open Swagger → login as demo → copy `accessToken` → Authorize  
2. `GET /api/resumes` → note resume id  
3. `GET /api/jobs` → note a job id (e.g. Junior Java)  
4. `POST /api/match` with those ids → check score, matched/missing/related, explanation  
5. Repeat match → `cacheHit: true`  
6. `POST /api/match/recommend-jobs` → read `strategy` + ranked list  
7. `GET /api/search/autocomplete?q=spr&type=SKILL` → spring* suggestions  
8. `GET /api/search?q=java,docker&target=JOB&mode=OR`  
9. `GET /api/skills/java/related?depth=2`  
10. `GET /api/dashboard` → counts + recommendations  
11. `GET /api/match/cache-stats` → hits increased  

---

## Interview talking points (short)

- **Jaccard** is transparent: score = matched / union — easy to explain matched vs missing skills.  
- **Inverted index** avoids scoring every job; candidates share ≥1 skill.  
- **Top-K heap** beats full sort when you only need K results.  
- **Trie** beats SQL `LIKE 'x%'` table scans for autocomplete as vocabulary grows.  
- **BFS** on a curated skill graph suggests learning paths without ML.  
- **Cache** makes repeated dashboard/match clicks cheap; invalidate on writes.  
- **PDFBox** is ingestion only — matching always runs on normalized skill sets.

---

## Project timeline

| Day | Focus |
|-----|--------|
| **1** | Backend: auth, CRUD, PDF extract, algorithms, match/search, seed, dashboard |
| **2** | React UI: auth, resumes/jobs, match explanation, search, dashboard |
| **3** | Enterprise UX: sidebar shell, PDF preview APIs, match history, polished tables/charts |

---

## Security notes

- Passwords hashed with **BCrypt**  
- Stateless **JWT** (HS256)  
- Dev JWT secret is for local use only — override with `JWT_SECRET` in real deployments  
- Demo password is for local demos only  

---

## License

Personal learning / portfolio project.
