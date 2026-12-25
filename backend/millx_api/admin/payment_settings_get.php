<?php
include "../config/db.php";
header("Content-Type: application/json");

if ($_SERVER['REQUEST_METHOD'] !== 'GET' && $_SERVER['REQUEST_METHOD'] !== 'POST') {
    echo json_encode(["status" => "error", "message" => "Invalid request method"]);
    exit;
}

$headers = getallheaders();
$authHeader = $headers['Authorization'] ?? $headers['authorization'] ?? '';
$token = (strpos($authHeader, 'Bearer ') === 0) ? substr($authHeader, 7) : trim($authHeader);
$token = mysqli_real_escape_string($conn, $token);

if ($token === '') {
    echo json_encode(["status" => "error", "message" => "Authorization token required"]);
    exit;
}

$qTok = mysqli_query($conn, "SELECT user_id FROM user_tokens WHERE token = '$token'");
if (!$qTok || mysqli_num_rows($qTok) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid or expired token"]);
    exit;
}

$res = mysqli_query($conn, "SELECT id, business_name, upi_id, qr_image, upi_enabled, cash_enabled, updated_at FROM payment_settings WHERE id = 1 LIMIT 1");
if (!$res || mysqli_num_rows($res) === 0) {
    echo json_encode([
        "status" => "success",
        "settings" => [
            "business_name" => "M.R.R Rice Mill",
            "upi_id" => "",
            "qr_image" => "",
            "upi_enabled" => 0,
            "cash_enabled" => 1,
            "upi_configured" => false
        ]
    ]);
    exit;
}

$row = mysqli_fetch_assoc($res);
$upiConfigured = (!empty(trim($row['upi_id'])) && !empty(trim($row['qr_image'])));

echo json_encode([
    "status" => "success",
    "settings" => [
        "business_name" => $row['business_name'],
        "upi_id" => $row['upi_id'],
        "qr_image" => $row['qr_image'],
        "upi_enabled" => intval($row['upi_enabled']),
        "cash_enabled" => intval($row['cash_enabled']),
        "upi_configured" => $upiConfigured,
        "updated_at" => $row['updated_at']
    ]
]);
exit;
?>
