# Interview notes — Job Match / Resume Matcher

Use this as a study sheet before interviews.

## 60-second project pitch

> I built a resume–job matching system in Spring Boot that scores fit using Jaccard similarity on normalized skill sets. Search uses an inverted index, autocomplete uses a Trie, recommendations use a Top-K min-heap, and related skills use BFS on a skill graph. I also cache repeated matches and extract PDF text once at upload so matching stays cheap.

## Deep dive prompts & answers

### Q: How do you score a resume against a job?

Normalize skills to a catalog (aliases like `js` → `javascript`).  
Score = \|A ∩ B\| / \|A ∪ B\| (Jaccard).  
Return matched skills, missing skills (in job not resume), and an English explanation string.

Naive alternative: nested loops over raw tokens — O(n·m) string compares, brittle casing.

### Q: How do recommendations stay fast with many jobs?

1. Build inverted index: skill → job IDs  
2. Candidate set = UNION of posting lists for resume skills (C ≪ N)  
3. Jaccard each candidate  
4. Keep Top-K with a size-K min-heap → O(C log K) instead of sorting all N  

If the index finds no overlap, we fall back to a full scan and expose that in `strategy`.

### Q: Why a Trie for autocomplete?

Prefix walk is O(prefix length + results). Scanning every skill with `startsWith` is O(vocabulary × length) per keystroke.

### Q: How do related skills work?

Seeded undirected edges (e.g. java—spring boot—spring security).  
BFS from missing skills to depth d suggests neighbors the candidate might learn next.  
Not ML — quality depends on graph curation.

### Q: Cache hit vs miss?

Key like `match:{resumeId}:{jobId}`. First request computes and stores; second returns cached payload with `cacheHit=true`. Writes to resumes/jobs invalidate caches.

### Q: Where does PDF fit?

PDFBox extracts text at upload (`sourceType=PDF`). Matching never re-opens the PDF. Scanned/image PDFs need OCR (out of scope).

### Q: Security model?

Register/login with BCrypt hashes; JWT Bearer for protected routes; DTOs only (no entity leak); centralized `@RestControllerAdvice`.

## Complexity table (memorize)

| Algo | Better than | Big-O win |
|------|-------------|-----------|
| Trie | Linear vocabulary scan | O(P+R) |
| Inverted index | Scan all docs | O(postings) |
| Jaccard sets | Nested string loops | O(\|A\|+\|B\|) |
| Top-K heap | Full sort | O(N log K) |
| BFS | All-pairs matrix | O(neighborhood) |
| Cache | Recompute | O(1) hit |

## Extension ideas (if interviewer asks “what next?”)

- Flyway migrations instead of `ddl-auto=update`  
- Refresh tokens + logout blacklist  
- Elasticsearch for full-text beyond skills  
- Skill weights / must-have vs nice-to-have  
- OCR for scanned PDFs  
- Redis shared cache for multi-instance deploy  
