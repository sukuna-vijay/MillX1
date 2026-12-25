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

$qAuth = mysqli_query($conn, "SELECT u.id, u.role FROM user_tokens t JOIN users u ON t.user_id = u.id WHERE t.token = '$token'");
if (!$qAuth || mysqli_num_rows($qAuth) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid token"]);
    exit;
}
$authUser = mysqli_fetch_assoc($qAuth);
if ($authUser['role'] !== 'admin') {
    echo json_encode(["status" => "error", "message" => "Admin access required"]);
    exit;
}
$adminId = intval($authUser['id']);

$data = json_decode(file_get_contents("php://input"), true) ?: $_POST;
$orderId = intval($data['order_id'] ?? 0);
$action = strtolower(trim($data['action'] ?? ''));
$reason = trim($data['rejection_reason'] ?? '');

if ($orderId <= 0 || !in_array($action, ['verify', 'reject'])) {
    echo json_encode(["status" => "error", "message" => "Valid order_id and action (verify/reject) are required"]);
    exit;
}

if ($action === 'reject' && $reason === '') {
    echo json_encode(["status" => "error", "message" => "Please provide a rejection reason"]);
    exit;
}

$oStmt = $conn->prepare("SELECT id, user_id, order_ref, payment_status FROM orders WHERE id = ? LIMIT 1");
$oStmt->bind_param("i", $orderId);
$oStmt->execute();
$oRes = $oStmt->get_result();
if (!$oRes || $oRes->num_rows === 0) {
    $oStmt->close();
    echo json_encode(["status" => "error", "message" => "Order not found"]);
    exit;
}
$order = $oRes->fetch_assoc();
$oStmt->close();

$customerId = intval($order['user_id']);
$orderRef = $order['order_ref'] ?: ('ORD-' . $orderId);

if ($action === 'verify') {
    $up = $conn->prepare("UPDATE orders SET payment_status = 'Verified', payment_rejection_reason = NULL, payment_verified_at = NOW() WHERE id = ?");
    $up->bind_param("i", $orderId);
    $ok = $up->execute();
    $up->close();
    if (!$ok) {
        echo json_encode(["status" => "error", "message" => "Failed to verify payment"]);
        exit;
    }
    logActivity($conn, 'payment_verified', 'Payment Verified', "Order #$orderRef payment verified", $adminId, $orderId);
    createNotificationAndPush(
        $conn,
        $customerId,
        'user',
        'Payment Verified',
        "Your payment for Order #$orderRef has been verified by MillX.",
        'system',
        $orderId,
        'my_orders'
    );
    echo json_encode(["status" => "success", "message" => "Payment verified successfully", "payment_status" => "Verified"]);
} else {
    $up = $conn->prepare("UPDATE orders SET payment_status = 'Rejected', payment_rejection_reason = ?, payment_verified_at = NULL WHERE id = ?");
    $up->bind_param("si", $reason, $orderId);
    $ok = $up->execute();
    $up->close();
    if (!$ok) {
        echo json_encode(["status" => "error", "message" => "Failed to reject payment"]);
        exit;
    }
    logActivity($conn, 'payment_rejected', 'Payment Rejected', "Order #$orderRef rejected: $reason", $adminId, $orderId);
    createNotificationAndPush(
        $conn,
        $customerId,
        'user',
        'Payment Verification Failed',
        "Payment for Order #$orderRef was rejected: $reason. Please resubmit in My Orders.",
        'alert',
        $orderId,
        'my_orders'
    );
    echo json_encode(["status" => "success", "message" => "Payment rejected", "payment_status" => "Rejected"]);
}
exit;
?>
