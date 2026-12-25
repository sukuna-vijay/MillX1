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

$q = mysqli_query(
    $conn,
    "SELECT u.role
     FROM user_tokens t
     JOIN users u ON t.user_id = u.id
     WHERE t.token = '$token'"
);

if (!$q || mysqli_num_rows($q) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid or expired token"]);
    exit;
}

$role = mysqli_fetch_assoc($q)['role'];
if ($role !== 'admin') {
    echo json_encode(["status" => "error", "message" => "Admin access required"]);
    exit;
}

$data = json_decode(file_get_contents("php://input"), true);
$mode = strtolower(trim($data['mode'] ?? 'completed'));

$activeFilter = "LOWER(COALESCE(order_status, '')) NOT IN ('pending', 'processing', 'milling', 'quality')";

if ($mode === 'selected') {
    $ids = $data['order_ids'] ?? [];
    if (!is_array($ids) || count($ids) === 0) {
        echo json_encode(["status" => "error", "message" => "No orders selected"]);
        exit;
    }
    $cleanIds = array_filter(array_map('intval', $ids), function($v) { return $v > 0; });
    if (count($cleanIds) === 0) {
        echo json_encode(["status" => "error", "message" => "Invalid order selection"]);
        exit;
    }
    $idList = implode(',', $cleanIds);
    $sql = "UPDATE orders SET admin_hidden = 1 WHERE id IN ($idList) AND $activeFilter";
} elseif ($mode === 'completed' || $mode === 'all') {
    // Preserve pending, processing, milling, quality orders
    $sql = "UPDATE orders SET admin_hidden = 1 WHERE COALESCE(admin_hidden, 0) = 0 AND $activeFilter";
} else {
    echo json_encode(["status" => "error", "message" => "Invalid clear mode"]);
    exit;
}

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
