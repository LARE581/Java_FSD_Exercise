# Employee Management System

Spring Boot 3.5.7 + Java 21 + MongoDB Atlas REST API.

## 1. Open the correct folder
Extract the ZIP. In VS Code choose File > Open Folder and open the `EmployeeManagement` folder that contains `pom.xml`.

## 2. Configure MongoDB Atlas
In Atlas, create a database user and allow your current IP address under Network Access.
Copy the connection string and replace `<password>` with the database user's password and add the database name `employeemanagement`.

Set an environment variable in the VS Code terminal (PowerShell):
```powershell
$env:EMPLOYEE_MONGODB_URI="mongodb+srv://YOUR_DB_USER:YOUR_PASSWORD@YOUR_CLUSTER.mongodb.net/employeemanagement?retryWrites=true&w=majority"
```
Keep the URI private. Do not commit it to GitHub. If the password contains special characters, URL-encode them.

## 3. Run
```powershell
.\mvnw.cmd clean
.\mvnw.cmd spring-boot:run
```
If you use installed Maven instead:
```powershell
mvn clean
mvn spring-boot:run
```

## 4. Swagger
Open: http://localhost:8080/swagger-ui/index.html

## API endpoints
- POST `/api/employees` - add employee
- POST `/api/employees/bulk` - add several employees
- GET `/api/employees` - list all
- GET `/api/employees/{id}` - get one
- PUT `/api/employees/{id}` - update
- DELETE `/api/employees/{id}` - delete
- GET `/api/employees/search/name?name=Reshma` - search name
- GET `/api/employees/search/department?department=IT` - search department
- PATCH `/api/employees/{id}/status?active=false` - activate/deactivate

## Sample JSON
```json
{
  "fullName": "Reshma",
  "email": "reshma@example.com",
  "phone": "9876543210",
  "department": "IT",
  "designation": "Software Developer",
  "salary": 35000,
  "joiningDate": "2026-01-15",
  "employmentType": "FULL_TIME"
}
```
Use a joining date that is today or earlier because future joining dates are rejected by validation.

## Notes
- MongoDB creates the employee ID automatically.
- The `employees` collection is created automatically on the first insert.
- This is a backend REST API project; Swagger is provided for browser-based testing.
- Passwords and credentials are intentionally not stored in the employee model or source code.
