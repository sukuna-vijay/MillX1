<?php
ob_start();
error_reporting(0);
ini_set('display_errors', 0);

header("Access-Control-Allow-Origin: *");
header("Content-Type: application/json; charset=UTF-8");
header("Access-Control-Allow-Methods: POST");
header("Access-Control-Max-Age: 3600");
header("Access-Control-Allow-Headers: Content-Type, Access-Control-Allow-Headers, Authorization, X-Requested-With");

require_once '../config/db.php';
require_once '../config/mail.php';
require_once '../vendor/PHPMailer/src/Exception.php';
require_once '../vendor/PHPMailer/src/PHPMailer.php';
require_once '../vendor/PHPMailer/src/SMTP.php';

use PHPMailer\PHPMailer\PHPMailer;
use PHPMailer\PHPMailer\Exception;

$data = json_decode(file_get_contents("php://input"));
$email = trim($data->email ?? '');
$type  = trim($data->type ?? 'signup');

if ($email === '' || !filter_var($email, FILTER_VALIDATE_EMAIL)) {
    ob_end_clean();
    http_response_code(400);
    echo json_encode(["success" => false, "message" => "Valid email is required."]);
    exit;
}

$stmt = $conn->prepare("SELECT id, name, status, IF(otp_last_sent_at IS NOT NULL AND otp_last_sent_at > DATE_SUB(NOW(), INTERVAL 30 SECOND), TIMESTAMPDIFF(SECOND, NOW(), DATE_ADD(otp_last_sent_at, INTERVAL 30 SECOND)), 0) AS wait_seconds FROM users WHERE email = ? LIMIT 1");
$stmt->bind_param("s", $email);
$stmt->execute();
$res = $stmt->get_result();

if ($res->num_rows === 0) {
    ob_end_clean();
    http_response_code(404);
    echo json_encode(["success" => false, "message" => "Email address not found."]);
    exit;
}

$user = $res->fetch_assoc();

if ($type === 'signup' && (int)$user['status'] === 1) {
    ob_end_clean();
    http_response_code(400);
    echo json_encode(["success" => false, "message" => "Account already verified. Please login."]);
    exit;
}

$waitSeconds = (int)$user['wait_seconds'];
if ($waitSeconds > 0) {
    ob_end_clean();
    http_response_code(429);
    echo json_encode(["success" => false, "message" => "Please wait {$waitSeconds}s before requesting a new OTP."]);
    exit;
}

$otp = sprintf("%06d", random_int(100000, 999999));
$otpHash = password_hash($otp, PASSWORD_BCRYPT);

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
    $mail->addAddress($email, $user['name']);
    $mail->isHTML(true);
    $mail->Subject = 'MillX - Your New 6-Digit OTP';
    $mail->Body    = "Hello {$user['name']},<br><br>Your new 6-digit OTP is: <b>{$otp}</b><br><br>This OTP is valid for 5 minutes.";
    $mail->AltBody = "Hello {$user['name']},\n\nYour new 6-digit OTP is: {$otp}\n\nThis OTP is valid for 5 minutes.";
    $mail->send();
} catch (Exception $e) {
    ob_end_clean();
    http_response_code(500);
    echo json_encode(["success" => false, "message" => "Failed to send OTP: " . $mail->ErrorInfo]);
    exit;
}

// Invalidate previous OTP and store new hashed OTP with 5-minute expiry
$upd = $conn->prepare("UPDATE users SET reset_otp = ?, reset_otp_expires_at = DATE_ADD(NOW(), INTERVAL 5 MINUTE), otp_last_sent_at = NOW() WHERE id = ?");
$upd->bind_param("si", $otpHash, $user['id']);
$upd->execute();

ob_end_clean();
http_response_code(200);
echo json_encode(["success" => true, "message" => "New OTP sent to your email."]);
?>
