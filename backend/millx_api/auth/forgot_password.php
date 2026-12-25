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

if ($email !== '') {
    $stmt = $conn->prepare("SELECT id, name FROM users WHERE email = ?");
    $stmt->bind_param("s", $email);
    $stmt->execute();
    $result = $stmt->get_result();

    if ($result->num_rows > 0) {
        $user = $result->fetch_assoc();
        $name = $user['name'];

        $otp = sprintf("%06d", random_int(100000, 999999));
        $otpHash = password_hash($otp, PASSWORD_BCRYPT);

        $update_stmt = $conn->prepare("UPDATE users SET reset_otp = ?, reset_otp_expires_at = DATE_ADD(NOW(), INTERVAL 5 MINUTE), otp_last_sent_at = NOW() WHERE email = ?");
        $update_stmt->bind_param("ss", $otpHash, $email);
        $update_stmt->execute();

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
            $mail->Subject = 'Your Password Reset OTP';
            $mail->Body    = "Hello {$name},<br><br>Your 6-digit password reset OTP is: <b>{$otp}</b><br><br>This OTP is valid for 5 minutes.";
            $mail->AltBody = "Hello {$name},\n\nYour 6-digit password reset OTP is: {$otp}\n\nThis OTP is valid for 5 minutes.";

            $mail->send();
            ob_end_clean();
            http_response_code(200);
            echo json_encode(["success" => true, "message" => "OTP sent to email successfully."]);
        } catch (Exception $e) {
            ob_end_clean();
            http_response_code(500);
            echo json_encode(["success" => false, "message" => "Message could not be sent. Mailer Error: {$mail->ErrorInfo}"]);
        }
    } else {
        ob_end_clean();
        http_response_code(404);
        echo json_encode(["success" => false, "message" => "Email address not found."]);
    }
} else {
    ob_end_clean();
    http_response_code(400);
    echo json_encode(["success" => false, "message" => "Email is required."]);
}
?>
