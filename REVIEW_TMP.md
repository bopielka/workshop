# Code review 2026-12-23: bigger topics

Temporary file, to be deleted. Small defects are already fixed in the code. Points 1–4, 8 and 9 are
done; 5–7 and 10 stay as they are.

### 1. ✅ DONE: No limit on login attempts
After 5 failed attempts from one address the next ones get 429 for 15 minutes (`LoginLimitFilter`).
**To check before the deploy:** `dig +short AAAA auto.opielka.pl` should print nothing. Over IPv6 Docker
may show the backend one shared address for everybody, and then a stranger can lock the administrator
out. After the deploy it is worth a live check: 5 wrong passwords from a phone (LTE) must not block a
login from the computer.

### 2. ✅ DONE: Photos in full size
New photos are saved as a JPEG of at most 1920 px, without the GPS data from EXIF (`PhotoScaler`).

### 3. ✅ DONE: Every `GET` was public by default
Only the addresses in `SecurityConfig.PUBLIC_READS` are public.

### 4. ✅ DONE: No Content-Security-Policy
Set in `reverse-proxy/Caddyfile`.

### 5. 📌 STAYS in todo.md: Database backups only by hand

### 6. 🚫 STAYS: Photos added before this change remain big
In production the old photos still have up to 10 MB, may still contain EXIF (also the place they were
taken in) and load slowly.
**Proposal:** scale them once when the backend starts, after a database backup.

### 7. 🚫 STAYS: The "newest" cars on the home page are the most expensive ones
`GET /cars/latest` sorts by price (`findTop12ByIsDraftFalseOrderByPriceDesc`), while the README says newest.
**Proposal:** either sort by newest, or change the name and the README.

### 8. ✅ DONE: The local password did not come from `.env`
`docker-compose.dev.yml` replaced it with admin / admin. Now it always comes from `.env`.

### 9. ✅ DONE: The car card was not a link
It only reacted to a click: it could not be opened in a new tab or with the keyboard, and search engines
could not follow it to the listing. Now it is an `<a routerLink>`.

### 10. 🚫 STAYS: Big first load
1.82 MB (364 kB compressed) against a budget of 500 kB, so every build warns. Skipped in pizza-time too.
