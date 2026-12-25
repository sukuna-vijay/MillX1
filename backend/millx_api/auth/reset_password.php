<?php
header("Access-Control-Allow-Origin: *");
header("Content-Type: application/json; charset=UTF-8");
header("Access-Control-Allow-Methods: POST");
header("Access-Control-Max-Age: 3600");
header("Access-Control-Allow-Headers: Content-Type, Access-Control-Allow-Headers, Authorization, X-Requested-With");

require_once '../config/db.php';

$data = json_decode(file_get_contents("php://input"));
$email = trim($data->email ?? '');
$otp   = trim($data->otp ?? '');
$new_password = $data->new_password ?? '';

if ($email === '' || $otp === '' || $new_password === '') {
    http_response_code(400);
    echo json_encode(["success" => false, "message" => "Email, OTP and new password are required."]);
    exit;
}

$stmt = $conn->prepare("SELECT id, reset_otp, IF(reset_otp_expires_at IS NOT NULL AND reset_otp_expires_at > NOW(), 1, 0) AS not_expired FROM users WHERE email = ? LIMIT 1");
$stmt->bind_param("s", $email);
$stmt->execute();
$result = $stmt->get_result();

if ($result->num_rows > 0) {
    $user = $result->fetch_assoc();
    if (!empty($user['reset_otp']) && (int)$user['not_expired'] === 1 && password_verify($otp, $user['reset_otp'])) {
        $hashed_password = password_hash($new_password, PASSWORD_BCRYPT);
        $update_stmt = $conn->prepare("UPDATE users SET password = ?, reset_otp = NULL, reset_otp_expires_at = NULL WHERE id = ?");
        $update_stmt->bind_param("si", $hashed_password, $user['id']);

        if ($update_stmt->execute()) {
            http_response_code(200);
            echo json_encode(["success" => true, "message" => "Password reset successfully."]);
        } else {
            http_response_code(500);
            echo json_encode(["success" => false, "message" => "Unable to reset password. Please try again."]);
        }
    } else {
        http_response_code(400);
        echo json_encode(["success" => false, "message" => "Invalid or expired OTP."]);
    }
} else {
    http_response_code(404);
    echo json_encode(["success" => false, "message" => "User not found."]);
}
?>
