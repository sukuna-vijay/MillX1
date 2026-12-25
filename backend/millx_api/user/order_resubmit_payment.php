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

$tokenQuery = mysqli_query($conn, "SELECT user_id FROM user_tokens WHERE token = '$token'");
if (!$tokenQuery || mysqli_num_rows($tokenQuery) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid or expired token"]);
    exit;
}
$userId = intval(mysqli_fetch_assoc($tokenQuery)['user_id']);

$orderId = intval($_POST['order_id'] ?? 0);
$upiTxnRef = trim($_POST['upi_txn_ref'] ?? '');

if ($orderId <= 0 || strlen($upiTxnRef) < 6) {
    echo json_encode(["status" => "error", "message" => "Valid order_id and UPI Transaction ID / UTR are required"]);
    exit;
}

$oStmt = $conn->prepare("SELECT id, order_ref, order_status, payment_status FROM orders WHERE id = ? AND user_id = ? LIMIT 1");
$oStmt->bind_param("ii", $orderId, $userId);
$oStmt->execute();
$oRes = $oStmt->get_result();
if (!$oRes || $oRes->num_rows === 0) {
    $oStmt->close();
    echo json_encode(["status" => "error", "message" => "Order not found"]);
    exit;
}
$order = $oRes->fetch_assoc();
$oStmt->close();

if (strcasecmp($order['order_status'], 'Cancelled') === 0) {
    echo json_encode(["status" => "error", "message" => "Cannot submit payment for a cancelled order"]);
    exit;
}
if (strcasecmp($order['payment_status'], 'Verified') === 0) {
    echo json_encode(["status" => "error", "message" => "Payment is already verified"]);
    exit;
}

if (!isset($_FILES['payment_screenshot']) || $_FILES['payment_screenshot']['error'] !== UPLOAD_ERR_OK) {
    echo json_encode(["status" => "error", "message" => "Please upload your payment screenshot"]);
    exit;
}
$fileTmp = $_FILES['payment_screenshot']['tmp_name'];
if (intval($_FILES['payment_screenshot']['size']) > 5 * 1024 * 1024) {
    echo json_encode(["status" => "error", "message" => "Screenshot size must be under 5 MB"]);
    exit;
}
$finfo = finfo_open(FILEINFO_MIME_TYPE);
$mime = finfo_file($finfo, $fileTmp);
finfo_close($finfo);
$allowed = ['image/jpeg' => 'jpg', 'image/png' => 'png', 'image/webp' => 'webp'];
if (!isset($allowed[$mime])) {
    echo json_encode(["status" => "error", "message" => "Only JPG, PNG, or WEBP screenshots are allowed"]);
    exit;
}

$uploadDir = __DIR__ . '/../uploads/payments/';
if (!is_dir($uploadDir)) {
    mkdir($uploadDir, 0777, true);
}
$fileName = 'pay_' . $userId . '_' . time() . '_' . mt_rand(1000, 9999) . '.' . $allowed[$mime];
if (!move_uploaded_file($fileTmp, $uploadDir . $fileName)) {
    echo json_encode(["status" => "error", "message" => "Failed to save payment screenshot"]);
    exit;
}
$proofPath = 'uploads/payments/' . $fileName;

$upStmt = $conn->prepare("UPDATE orders SET payment_method = 'Google Pay / UPI', payment_status = 'Pending Verification', upi_txn_ref = ?, payment_proof_image = ?, payment_rejection_reason = NULL, payment_submitted_at = NOW() WHERE id = ? AND user_id = ?");
$upStmt->bind_param("ssii", $upiTxnRef, $proofPath, $orderId, $userId);
if (!$upStmt->execute()) {
    $upStmt->close();
    echo json_encode(["status" => "error", "message" => "Failed to update payment submission"]);
    exit;
}
$upStmt->close();

$ref = $order['order_ref'] ?: ('ORD-' . $orderId);
logActivity($conn, 'payment_submitted', 'Payment Resubmitted', "Order #$ref (UTR: $upiTxnRef)", $userId, $orderId);
notifyAllAdmins($conn, 'UPI Payment Resubmitted', "Customer resubmitted UPI payment for Order #$ref (UTR: $upiTxnRef).", 'alert', $orderId, 'customer_orders');

echo json_encode([
    "status" => "success",
    "message" => "Payment submitted for verification",
    "order_id" => $orderId,
    "order_ref" => $ref,
    "payment_status" => "Pending Verification"
]);
exit;
?>
