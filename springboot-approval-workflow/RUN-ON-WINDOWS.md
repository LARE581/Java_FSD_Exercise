# Run this project on Windows (VS Code)

## 1. Open the correct folder

Extract the ZIP. In VS Code choose **File → Open Folder** and select `approval-workflow-complete` (the folder that directly contains `pom.xml`). Do not open `src` or `original-project-reference`.

## 2. Check Java and Maven

Open Terminal → New Terminal (PowerShell):

```powershell
java -version
mvn -version
```

Use JDK 21 or newer.

## 3. Connect MongoDB Atlas

In MongoDB Atlas, open your cluster → Connect → Drivers and copy the Java connection string. Replace `<username>`, `<password>` and the cluster host. Add `/approval_flow_db` before the query string if it is not present. In PowerShell, set it for the current terminal session (do not commit the real URI):

```powershell
$env:MONGODB_URI = "mongodb+srv://YOUR_USERNAME:YOUR_PASSWORD@YOUR_CLUSTER/approval_flow_db?retryWrites=true&w=majority"
```

In Atlas → Network Access, allow your current IP address. In Database Access, confirm the database user and password. URL-encode special characters in the password.

For local MongoDB instead, skip the environment variable; the default is `mongodb://localhost:27017/approval_flow_db`.

## 4. Compile and run

```powershell
mvn clean package -DskipTests
mvn spring-boot:run
```

Keep the terminal open. The API runs on `http://localhost:8080`. Swagger UI: `http://localhost:8080/swagger-ui/index.html`.

## 5. Import the sample collections (optional)

Install MongoDB Database Tools, then run from the project root. Replace the URI with your Atlas URI. These commands use `--jsonArray` because the sample files contain JSON arrays.

```powershell
mongoimport --uri "$env:MONGODB_URI" --collection users --file .\sample-data\users.json --jsonArray
mongoimport --uri "$env:MONGODB_URI" --collection requests --file .\sample-data\requests.json --jsonArray
```

If using local MongoDB, use `mongodb://localhost:27017/approval_flow_db` in place of `$env:MONGODB_URI`. Import each file only once unless you intentionally clear the collections first; importing duplicates can violate the unique email/request number indexes.

## 6. Test the API

Open Swagger UI. User-management routes do not need `X-User-Id`. Every `/api/requests` route requires an `X-User-Id` header containing an existing user document's MongoDB `_id`. Get IDs from Atlas/Compass after importing `sample-data`. Use a USER id to create/submit, an ADMIN id to assign/close/archive, and a REVIEWER id to approve/reject.

## Important limitation

This guide intentionally implements **no login, no JWT and no Spring Security**. `X-User-Id` is only a workflow-learning mechanism; any caller can spoof it. Do not deploy this API publicly or use it with real confidential data until proper authentication and authorization are added.
