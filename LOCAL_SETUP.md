# Local setup

Run pos-api on your machine.

## Requirements

| | Version |
|---|---|
| JDK | 21+ |
| MySQL | 8.4 |
| MinIO | latest (stores product images) |

Use Docker or install them directly. You don't need Maven; use `./mvnw`.

## 1. MySQL

### With Docker

```bash
docker run -d --name pos-mysql -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=secret -e MYSQL_DATABASE=pos \
  mysql:8.4 --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci
```

The database is created. Use user `root`, password `secret`.

### Without Docker

Install and start:

| System | Commands |
|---|---|
| macOS | `brew install mysql@8.4` then `brew services start mysql@8.4` |
| Ubuntu | `sudo apt install mysql-server` then `sudo systemctl enable --now mysql` |
| Windows | [MySQL Installer](https://dev.mysql.com/downloads/installer/) → Server only, 8.4, port 3306 |

On macOS, also add it to your PATH:

```bash
echo 'export PATH="$(brew --prefix mysql@8.4)/bin:$PATH"' >> ~/.zshrc && source ~/.zshrc
```

Open MySQL as root (macOS: `mysql -u root`, Ubuntu: `sudo mysql`, Windows: MySQL Command Line Client) and run:

```sql
CREATE DATABASE pos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'pos'@'localhost' IDENTIFIED BY 'pos_local';
GRANT ALL PRIVILEGES ON pos.* TO 'pos'@'localhost';
```

Use user `pos`, password `pos_local`. Don't use `root`: on Ubuntu it can't sign in with a password.

## 2. MinIO

### With Docker

```bash
docker run -d --name pos-minio -p 9000:9000 -p 9001:9001 \
  -e MINIO_ROOT_USER=minioadmin -e MINIO_ROOT_PASSWORD=minioadmin \
  -v pos-minio-data:/data \
  minio/minio server /data --console-address ":9001"
```

Create the bucket and make its images public:

```bash
docker exec pos-minio sh -c '
  mc alias set local http://localhost:9000 minioadmin minioadmin &&
  mc mb local/pos-images &&
  mc anonymous set download local/pos-images'
```

### Without Docker

Install MinIO and its client `mc`:

| System | Commands |
|---|---|
| macOS | `brew install minio/stable/minio minio/stable/mc` |
| Linux | Download [minio](https://dl.min.io/server/minio/release/linux-amd64/minio) and [mc](https://dl.min.io/client/mc/release/linux-amd64/mc), then `chmod +x minio mc` |
| Windows | Download [minio.exe](https://dl.min.io/server/minio/release/windows-amd64/minio.exe) and [mc.exe](https://dl.min.io/client/mc/release/windows-amd64/mc.exe) |

Start it (keep this terminal open):

```bash
minio server ~/minio-data --console-address ":9001"
```

In another terminal, create the bucket:

```bash
mc alias set local http://localhost:9000 minioadmin minioadmin
mc mb local/pos-images
mc anonymous set download local/pos-images
```

### Check

- API: http://localhost:9000
- Console: http://localhost:9001 (`minioadmin` / `minioadmin`)
- Images are public at `http://localhost:9000/pos-images/<file>`

> pos-api signs in to MinIO as `minioadmin` / `minioadmin` by default. If you start MinIO with a different
> `MINIO_ROOT_USER` or `MINIO_ROOT_PASSWORD`, set `S3_ACCESS_KEY` and `S3_SECRET_KEY` to the same values (step 3).

## 3. Environment variables

| Variable | Default | Docker | Without Docker |
|---|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/pos` | default | default |
| `DB_USER_NAME` | `root` | default | `pos` |
| `DB_PASSWORD` | *(empty)* | `secret` | `pos_local` |
| `JWT_SECRET` | dev key in Git | optional | optional |
| `S3_ENDPOINT` | `http://localhost:9000` | default | default |
| `S3_ACCESS_KEY` | `minioadmin` | default | default |
| `S3_SECRET_KEY` | `minioadmin` | default | default |
| `S3_BUCKET` | `pos-images` | default | default |
| `S3_PUBLIC_URL` | `http://localhost:9000/pos-images` | default | default |
| `S3_REGION` | `us-east-1` | default | default |
| `S3_PATH_STYLE` | `true` | default | default (keep `true` for MinIO) |

```bash
# macOS / Linux
export DB_USER_NAME=pos DB_PASSWORD=pos_local
```

```powershell
# Windows PowerShell
$env:DB_USER_NAME = "pos"; $env:DB_PASSWORD = "pos_local"
```

In IntelliJ, set them in **Run → Edit Configurations → Environment variables**.

For a real server, always set your own `JWT_SECRET`: `openssl rand -base64 32`.

`S3_ACCESS_KEY` and `S3_SECRET_KEY` must match the MinIO login (`MINIO_ROOT_USER` / `MINIO_ROOT_PASSWORD` in step 2).
For a real server, set your own S3 keys too; never use `minioadmin`.

## 4. Run

```bash
./mvnw spring-boot:run       # Windows: mvnw.cmd spring-boot:run
```

The first start creates all tables and a default store and user. The API runs at http://localhost:8080.

## 5. Sign in

| | |
|---|---|
| User | `admin` |
| Password | `ChangeMe123!` |
| Swagger | http://localhost:8080/swagger-ui.html |

In Swagger: run `POST /api/v1/auth/login`, copy `data.token`, click **Authorize**, paste it.

With curl:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"ChangeMe123!"}' \
  | python3 -c 'import sys,json; print(json.load(sys.stdin)["data"]["token"])')

curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/store/1
```

Tokens last 15 minutes. Sign in again when you get `401`.

## 6. pos-web

Start the API first, then:

```bash
cd ../pos-web
pnpm install   # first time
pnpm start
```

Open http://localhost:4200. Requests to `/api` go to port 8080 (`proxy.conf.json`).

## Tests

```bash
./mvnw test
```

MySQL must be running.

Known issue: if it fails with *"The forked VM terminated"*, add `<argLine></argLine>` to `<properties>` in `pom.xml`.

## Reset

Deletes all local data. The next start rebuilds it.

```bash
docker rm -f pos-mysql pos-minio && docker volume rm pos-minio-data   # Docker, then run step 1 and 2 again
```

```sql
DROP DATABASE pos; CREATE DATABASE pos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;   -- without Docker
```

## Troubleshooting

| Error | Fix |
|---|---|
| `Communications link failure` | MySQL isn't running. Start it. |
| `Access denied for user` | Check `DB_USER_NAME` and `DB_PASSWORD`. On Ubuntu, use the `pos` user, not `root`. |
| `Unknown database 'pos'` | Run the `CREATE DATABASE` in step 1. |
| `Migration checksum mismatch` | Someone edited a migration that already ran. Add a new `V{n}__…sql` instead. Locally: reset. |
| `Schema-validation: missing column` | An entity doesn't match the database. Add a migration. |
| `Port 8080 was already in use` | `lsof -i :8080`, then stop that app. |
| `401` | Token missing or expired. Sign in again. |
| `mysql: command not found` (macOS) | Run the PATH line in step 1. |
| Image URL returns `403` | Run `mc anonymous set download local/pos-images`. |
| Upload returns `IMAGE_STORAGE_UNAVAILABLE` | pos-api can't write to MinIO. See below. |

### Upload says "Photos can't be uploaded right now"

The API returns `503 IMAGE_STORAGE_UNAVAILABLE` when MinIO refuses the upload or can't be reached.
The pos-api log shows the reason after `Couldn't upload … to bucket pos-images`:

| In the log | Cause | Fix |
|---|---|---|
| `InvalidAccessKeyId` or `SignatureDoesNotMatch` | pos-api and MinIO use different logins | Match them (below) |
| `NoSuchBucket` | The bucket doesn't exist | Run the `mc mb local/pos-images` step in step 2 |
| `Connection refused` | MinIO isn't running | `docker start pos-minio`, or start `minio server` |

To see which login your MinIO container has:

```bash
docker inspect pos-minio --format '{{range .Config.Env}}{{println .}}{{end}}' | grep MINIO_ROOT_USER
```

Then either:

- **Recreate MinIO with the default login.** This deletes its stored images.

  ```bash
  docker rm -f pos-minio && docker volume rm pos-minio-data
  ```

  Then run step 2 again.

- **Keep your MinIO** and give pos-api its login: set `S3_ACCESS_KEY` to the `MINIO_ROOT_USER` value and
  `S3_SECRET_KEY` to the password you started it with (step 3). Restart pos-api.
