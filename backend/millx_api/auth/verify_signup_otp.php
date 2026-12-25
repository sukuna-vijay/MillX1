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

if ($email === '' || $otp === '') {
    http_response_code(400);
    echo json_encode(["success" => false, "message" => "Email and OTP are required."]);
    exit;
}

if (!preg_match('/^\d{6}$/', $otp)) {
    http_response_code(400);
    echo json_encode(["success" => false, "message" => "Invalid OTP. Please enter a 6-digit code."]);
    exit;
}

$stmt = $conn->prepare("SELECT id, status, reset_otp, IF(reset_otp_expires_at IS NOT NULL AND reset_otp_expires_at > NOW(), 1, 0) AS not_expired FROM users WHERE email = ? LIMIT 1");
$stmt->bind_param("s", $email);
$stmt->execute();
$result = $stmt->get_result();

if ($result->num_rows === 0) {
    http_response_code(404);
    echo json_encode(["success" => false, "message" => "User not found."]);
    exit;
}

$user = $result->fetch_assoc();

if ((int)$user['status'] === 1) {
    http_response_code(400);
    echo json_encode(["success" => false, "message" => "Account already verified. Please login."]);
    exit;
}

if (empty($user['reset_otp'])) {
    http_response_code(400);
    echo json_encode(["success" => false, "message" => "Please Request a New OTP."]);
    exit;
}

if ((int)$user['not_expired'] !== 1) {
    // Invalidate expired OTP
    $clear = $conn->prepare("UPDATE users SET reset_otp = NULL, reset_otp_expires_at = NULL WHERE id = ?");
    $clear->bind_param("i", $user['id']);
    $clear->execute();

    http_response_code(400);
    echo json_encode(["success" => false, "message" => "OTP Expired. Please Request a New OTP."]);
    exit;
}

if (!password_verify($otp, $user['reset_otp'])) {
    http_response_code(400);
    echo json_encode(["success" => false, "message" => "Invalid OTP."]);
    exit;
}

// Mark OTP as used & activate account
$update_stmt = $conn->prepare("UPDATE users SET status = 1, reset_otp = NULL, reset_otp_expires_at = NULL WHERE id = ?");
$update_stmt->bind_param("i", $user['id']);

if ($update_stmt->execute()) {
    http_response_code(200);
    echo json_encode(["success" => true, "message" => "OTP Verified Successfully."]);
} else {
    http_response_code(500);
    echo json_encode(["success" => false, "message" => "Failed to activate account."]);
}
?>
