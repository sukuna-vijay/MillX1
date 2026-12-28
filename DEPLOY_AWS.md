# MillX AWS Deployment Guide (EC2 Ubuntu)

## 1. Clone Repository on AWS EC2
```bash
sudo apt update && sudo apt install -y apache2 php php-mysqli php-gd php-curl php-mbstring mysql-server git unzip
curl -fsSL https://deb.nodesource.com/setup_22.x | sudo -E bash -
sudo apt install -y nodejs

git clone https://github.com/sukuna-vijay/MillX1.git /var/www/MillX1
```

## 2. Import Full XAMPP MySQL Database
```bash
sudo mysql -e "CREATE DATABASE IF NOT EXISTS millx_db CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
sudo mysql -e "CREATE USER IF NOT EXISTS 'millx_user'@'localhost' IDENTIFIED BY 'STRONG_PASSWORD_HERE';"
sudo mysql -e "GRANT ALL PRIVILEGES ON millx_db.* TO 'millx_user'@'localhost'; FLUSH PRIVILEGES;"
sudo mysql millx_db < /var/www/MillX1/backend/millx_api/millx_db_full_export.sql
```
Update `/var/www/MillX1/backend/millx_api/config/db.php` with `$user = "millx_user"; $pass = "STRONG_PASSWORD_HERE";`.

## 3. Deploy PHP Backend (`/millx_api`) & React Website (`/`)
```bash
sudo ln -s /var/www/MillX1/backend/millx_api /var/www/html/millx_api
sudo chown -R www-data:www-data /var/www/MillX1/backend/millx_api/uploads

cd /var/www/MillX1/web
npm ci
npm run build
sudo cp -r dist/* /var/www/html/
```

Enable Apache `mod_rewrite` + `mod_headers` and SPA fallback in `/etc/apache2/sites-available/000-default.conf`:
```bash
sudo a2enmod rewrite headers
sudo systemctl restart apache2
```
*(Ensure `<Directory /var/www/html>` has `AllowOverride All` and add a `.htaccess` in `/var/www/html/` for React Router fallback, excluding `/millx_api`.)*

## 4. Connect Android App to AWS
1. Update `BASE_URL` in `froentend/app/src/main/java/com/example/millx/ApiClient.java` to `https://your-domain.com/millx_api/` (or `http://YOUR_EC2_PUBLIC_IP/millx_api/`).
2. If using HTTP with an IP before adding SSL, add your EC2 IP to `froentend/app/src/main/res/xml/network_security_config.xml`.
3. Rebuild the release/debug APK: `./gradlew assembleDebug` (or `assembleRelease`).
