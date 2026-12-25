<?php
ob_start();
error_reporting(0);
ini_set('display_errors', 0);

require_once "../config/db.php";
require_once "../config/mail.php";
require_once "../vendor/PHPMailer/src/Exception.php";
require_once "../vendor/PHPMailer/src/PHPMailer.php";
require_once "../vendor/PHPMailer/src/SMTP.php";

use PHPMailer\PHPMailer\PHPMailer;
use PHPMailer\PHPMailer\Exception;

header("Content-Type: application/json; charset=UTF-8");

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    ob_end_clean();
    echo json_encode(["status" => "error", "message" => "Invalid request method"]);
    exit;
}

$raw  = file_get_contents("php://input");
$data = json_decode($raw, true);

if (!is_array($data)) {
    ob_end_clean();
    echo json_encode(["status" => "error", "message" => "Invalid JSON format"]);
    exit;
}

$name  = trim($data['name'] ?? '');
$email = trim($data['email'] ?? '');
$phone = preg_replace('/\s+/', '', trim($data['phone'] ?? ''));
$pass  = trim($data['password'] ?? '');

if ($name === '' || $email === '' || $phone === '' || $pass === '') {
    ob_end_clean();
    echo json_encode(["status" => "error", "message" => "All fields required"]);
    exit;
}

if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    ob_end_clean();
    echo json_encode(["status" => "error", "message" => "Invalid email address"]);
    exit;
}

if (!preg_match('/^[0-9+\-]{8,15}$/', $phone)) {
    ob_end_clean();
    echo json_encode(["status" => "error", "message" => "Invalid phone number"]);
    exit;
}

if (strlen($pass) < 6) {
    ob_end_clean();
    echo json_encode(["status" => "error", "message" => "Password must be at least 6 characters"]);
    exit;
}

// Check duplicate verified email or phone
$dupStmt = $conn->prepare("SELECT id, email, phone, status, IF(otp_last_sent_at IS NOT NULL AND otp_last_sent_at > DATE_SUB(NOW(), INTERVAL 30 SECOND), 1, 0) AS rate_limited FROM users WHERE email = ? OR phone = ?");
$dupStmt->bind_param("ss", $email, $phone);
$dupStmt->execute();
$dupRes = $dupStmt->get_result();

$existingUnverifiedId = null;
while ($row = $dupRes->fetch_assoc()) {
    if ((int)$row['status'] === 1) {
        ob_end_clean();
        $msg = (strcasecmp($row['email'], $email) === 0)
            ? "Email already registered"
            : "Phone number already registered";
        echo json_encode(["status" => "error", "message" => $msg]);
        exit;
    }
    if (strcasecmp($row['email'], $email) === 0) {
        if ((int)$row['rate_limited'] === 1) {
            ob_end_clean();
            echo json_encode(["status" => "error", "message" => "OTP already sent. Please wait 30 seconds before retrying."]);
            exit;
        }
        $existingUnverifiedId = (int)$row['id'];
    }
}

$passwordHash = password_hash($pass, PASSWORD_BCRYPT);
$otp = sprintf("%06d", random_int(100000, 999999));
$otpHash = password_hash($otp, PASSWORD_BCRYPT);

// Send Mail first or rollback if mail fails so we never pretend OTP was sent
$mail = new PHPMailer(true);
try {
    $mail->isSMTP();
    $mail->Host       = SMTP_HOST;
    $mail->SMTPAuth   = true;
    $mail->Username   = SMTP_USER;
    $mail->Password   = SMTP_PASS;
    $mail->SMTPSecure = PHPMailer::ENCRYPTION_STARTTLS;
    $mail->Port       = SMTP_PORT;
    $mail->Timeout    = 10;
    $mail->SMTPDebug  = 0;

    $mail->SMTPOptions = [
        'ssl' => [
            'verify_peer' => false,
            'verify_peer_name' => false,
            'allow_self_signed' => true
        ]
    ];

    $mail->setFrom(SMTP_FROM_EMAIL, SMTP_FROM_NAME);
    $mail->addAddress($email, $name);
    $mail->isHTML(true);
    $mail->Subject = 'MillX Account Verification OTP';
    $mail->Body    = "Hello {$name},<br><br>Your 6-digit verification OTP is: <b>{$otp}</b><br><br>This OTP is valid for 5 minutes.";
    $mail->AltBody = "Hello {$name},\n\nYour 6-digit verification OTP is: {$otp}\n\nThis OTP is valid for 5 minutes.";

    $mail->send();
} catch (Exception $e) {
    ob_end_clean();
    echo json_encode([
        "status"  => "error",
        "message" => "Failed to send OTP email: " . $mail->ErrorInfo
    ]);
    exit;
}

if ($existingUnverifiedId !== null) {
    $upd = $conn->prepare("UPDATE users SET name = ?, phone = ?, password = ?, reset_otp = ?, reset_otp_expires_at = DATE_ADD(NOW(), INTERVAL 5 MINUTE), otp_last_sent_at = NOW() WHERE id = ? AND status = 0");
    $upd->bind_param("ssssi", $name, $phone, $passwordHash, $otpHash, $existingUnverifiedId);
    $saved = $upd->execute();
} else {
    $ins = $conn->prepare("INSERT INTO users (name, email, phone, password, role, status, reset_otp, reset_otp_expires_at, otp_last_sent_at) VALUES (?, ?, ?, ?, 'user', 0, ?, DATE_ADD(NOW(), INTERVAL 5 MINUTE), NOW())");
    $ins->bind_param("sssss", $name, $email, $phone, $passwordHash, $otpHash);
    $saved = $ins->execute();
}

ob_end_clean();
if ($saved) {
    echo json_encode([
        "status"  => "success",
        "message" => "OTP sent to your email. Please verify within 5 minutes."
    ]);
} else {
    echo json_encode([
        "status"  => "error",
        "message" => "Failed to save account details"
    ]);
}
?>
