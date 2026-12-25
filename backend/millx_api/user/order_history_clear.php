<?php
include "../config/db.php";
header("Content-Type: application/json");

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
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

$tokenQuery = mysqli_query($conn, "SELECT user_id FROM user_tokens WHERE token = '$token'");
if (!$tokenQuery || mysqli_num_rows($tokenQuery) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid or expired token"]);
    exit;
}
$user_id = intval(mysqli_fetch_assoc($tokenQuery)['user_id']);

// Archive only this user's non-active/completed order history
$sql = "UPDATE orders
        SET user_hidden = 1
        WHERE user_id = $user_id
          AND COALESCE(user_hidden, 0) = 0
          AND LOWER(COALESCE(order_status, '')) NOT IN ('pending', 'processing', 'milling', 'quality')";

if (mysqli_query($conn, $sql)) {
    $cleared = mysqli_affected_rows($conn);
    echo json_encode([
        "status" => "success",
        "message" => "Order history cleared successfully",
        "cleared_count" => $cleared
    ]);
} else {
    echo json_encode(["status" => "error", "message" => "Failed to clear order history"]);
}
?>
