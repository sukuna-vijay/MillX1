<?php
include "../config/db.php";
include "../config/activity_helper.php";
include "../config/fcm_helper.php";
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

$tokenQuery = mysqli_query(
    $conn,
    "SELECT t.user_id, u.name AS customer_name
     FROM user_tokens t
     JOIN users u ON t.user_id = u.id
     WHERE t.token = '$token'
     LIMIT 1"
);
if (!$tokenQuery || mysqli_num_rows($tokenQuery) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid token"]);
    exit;
}
$authRow = mysqli_fetch_assoc($tokenQuery);
$user_id = intval($authRow['user_id']);
$customerName = $authRow['customer_name'] ?? 'Customer';

$data = json_decode(file_get_contents("php://input"), true);
$order_id = intval($data['order_id'] ?? 0);

if ($order_id <= 0) {
    echo json_encode(["status" => "error", "message" => "order_id is required"]);
    exit;
}

$verifyStmt = $conn->prepare("SELECT order_status FROM orders WHERE id = ? AND user_id = ? LIMIT 1");
$verifyStmt->bind_param("ii", $order_id, $user_id);
$verifyStmt->execute();
$verifyRes = $verifyStmt->get_result();

if ($verifyRes->num_rows === 0) {
    echo json_encode(["status" => "error", "message" => "Order not found or access denied"]);
    exit;
}

$order = $verifyRes->fetch_assoc();
$currentStatus = strtolower(trim($order['order_status'] ?? ''));

if ($currentStatus === 'cancelled') {
    echo json_encode(["status" => "error", "message" => "Order is already cancelled"]);
    exit;
}

if (!in_array($currentStatus, ['', 'booked', 'confirmed', 'processing', 'pending'])) {
    echo json_encode(["status" => "error", "message" => "Order cannot be cancelled in status: $currentStatus"]);
    exit;
}

$updStmt = $conn->prepare("UPDATE orders SET order_status = 'Cancelled' WHERE id = ? AND user_id = ?");
$updStmt->bind_param("ii", $order_id, $user_id);

if ($updStmt->execute() && $updStmt->affected_rows > 0) {
    $msg = "$customerName has cancelled Order #$order_id";
    logActivity($conn, 'order_cancelled', 'Order Cancelled', $msg, $user_id, $order_id);
    notifyAllAdmins(
        $conn,
        'Order Cancelled',
        $msg,
        'alert',
        $order_id,
        'customer_orders'
    );
    echo json_encode(["status" => "success", "message" => "Order cancelled successfully"]);
} else {
    echo json_encode(["status" => "error", "message" => "Failed to cancel order"]);
}
exit;
?>
