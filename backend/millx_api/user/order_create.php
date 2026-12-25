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
$user_id = intval(mysqli_fetch_assoc($tokenQuery)['user_id']);

// Support both JSON (Cash orders) and Multipart/Form-Data (UPI orders with screenshot)
$contentType = $_SERVER['CONTENT_TYPE'] ?? '';
if (stripos($contentType, 'application/json') !== false) {
    $data = json_decode(file_get_contents("php://input"), true) ?: [];
} else {
    $data = $_POST;
}

$product_id = intval($data['product_id'] ?? 0);
$quantity = intval($data['quantity'] ?? 0);
$address = trim($data['address'] ?? '');
$collection_method = trim($data['collection_method'] ?? ($address !== '' ? 'Home Delivery' : 'Self Pick Up'));
$payment_method = trim($data['payment_method'] ?? ($collection_method === 'Home Delivery' ? 'Cash on Delivery' : 'Cash on Pickup'));
$upi_txn_ref = trim($data['upi_txn_ref'] ?? '');

if ($product_id <= 0 || $quantity <= 0) {
    echo json_encode(["status" => "error", "message" => "product_id and quantity are required"]);
    exit;
}

// Fetch authoritative product price from DB
$pStmt = $conn->prepare("SELECT product_id, product_name, price, unit FROM prices WHERE product_id = ? LIMIT 1");
$pStmt->bind_param("i", $product_id);
$pStmt->execute();
$pRes = $pStmt->get_result();
if (!$pRes || $pRes->num_rows === 0) {
    $pStmt->close();
    echo json_encode(["status" => "error", "message" => "Invalid product"]);
    exit;
}
$productRow = $pRes->fetch_assoc();
$pStmt->close();

$productName = $productRow['product_name'];
$unitPrice = floatval($productRow['price']);
$unit = $productRow['unit'] ?: 'Bags';
$totalAmount = round($unitPrice * $quantity, 2);

// Check stock availability if a matching stock record exists
$sStmt = $conn->prepare("SELECT product_quantity FROM stock WHERE product_id = ? OR LOWER(TRIM(product_name)) = LOWER(TRIM(?)) LIMIT 1");
if ($sStmt) {
    $sStmt->bind_param("is", $product_id, $productName);
    $sStmt->execute();
    $sRes = $sStmt->get_result();
    if ($sRes && $sRes->num_rows > 0) {
        $availStock = floatval($sRes->fetch_assoc()['product_quantity']);
        if ($availStock > 0 && $quantity > $availStock) {
            $sStmt->close();
            echo json_encode(["status" => "error", "message" => "Requested quantity exceeds available stock ($availStock $unit)"]);
            exit;
        }
    }
    $sStmt->close();
}

// Validate payment method against payment_settings
$psRes = mysqli_query($conn, "SELECT upi_id, qr_image, upi_enabled, cash_enabled FROM payment_settings WHERE id = 1 LIMIT 1");
$ps = ($psRes && mysqli_num_rows($psRes) > 0) ? mysqli_fetch_assoc($psRes) : ['upi_enabled' => 0, 'cash_enabled' => 1, 'upi_id' => '', 'qr_image' => ''];

$isUpi = (stripos($payment_method, 'upi') !== false || stripos($payment_method, 'gpay') !== false || stripos($payment_method, 'google') !== false);
$paymentStatus = $isUpi ? 'Pending Verification' : 'Payment Due';
$proofPath = null;

if ($isUpi) {
    if (intval($ps['upi_enabled']) !== 1 || empty(trim($ps['upi_id'])) || empty(trim($ps['qr_image']))) {
        echo json_encode(["status" => "error", "message" => "UPI payment is currently unavailable. Please choose Cash or try later."]);
        exit;
    }
    if (strlen($upi_txn_ref) < 6) {
        echo json_encode(["status" => "error", "message" => "Please enter a valid UPI Transaction ID / UTR (at least 6 characters)"]);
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
    $fileName = 'pay_' . $user_id . '_' . time() . '_' . mt_rand(1000, 9999) . '.' . $allowed[$mime];
    if (!move_uploaded_file($fileTmp, $uploadDir . $fileName)) {
        echo json_encode(["status" => "error", "message" => "Failed to save payment screenshot"]);
        exit;
    }
    $proofPath = 'uploads/payments/' . $fileName;
} else {
    if (intval($ps['cash_enabled']) !== 1) {
        echo json_encode(["status" => "error", "message" => "Cash payment is currently disabled"]);
        exit;
    }
}

// Prevent accidental duplicate order within 5 seconds
$dupStmt = $conn->prepare("SELECT id FROM orders WHERE user_id = ? AND product_id = ? AND quantity = ? AND payment_method = ? AND created_at >= DATE_SUB(NOW(), INTERVAL 5 SECOND) LIMIT 1");
if ($dupStmt) {
    $dupStmt->bind_param("iiis", $user_id, $product_id, $quantity, $payment_method);
    $dupStmt->execute();
    $dupRes = $dupStmt->get_result();
    if ($dupRes && $dupRes->num_rows > 0) {
        $dupStmt->close();
        echo json_encode(["status" => "error", "message" => "Duplicate order request detected. Please check My Orders."]);
        exit;
    }
    $dupStmt->close();
}

$submittedAt = $isUpi ? date('Y-m-d H:i:s') : null;
$insStmt = $conn->prepare(
    "INSERT INTO orders (user_id, product_id, quantity, unit_price, total_amount, address, collection_method, payment_method, payment_status, upi_txn_ref, payment_proof_image, payment_submitted_at, order_status, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'Booked', NOW())"
);
if (!$insStmt) {
    echo json_encode(["status" => "error", "message" => "Failed to prepare order"]);
    exit;
}
$upiRefVal = $isUpi ? $upi_txn_ref : null;
$insStmt->bind_param(
    "iiiddsssssss",
    $user_id,
    $product_id,
    $quantity,
    $unitPrice,
    $totalAmount,
    $address,
    $collection_method,
    $payment_method,
    $paymentStatus,
    $upiRefVal,
    $proofPath,
    $submittedAt
);
if (!$insStmt->execute()) {
    $err = $insStmt->error;
    $insStmt->close();
    echo json_encode(["status" => "error", "message" => "Failed to place order: $err"]);
    exit;
}
$newOrderId = intval($insStmt->insert_id);
$insStmt->close();

$initials = strtoupper(preg_replace('/[^A-Za-z]/', '', substr($productName, 0, 2)));
if (strlen($initials) < 2) $initials = "MX";
$orderRef = $initials . "-" . str_pad((string)$newOrderId, 5, "0", STR_PAD_LEFT) . "-TX";
$upRef = $conn->prepare("UPDATE orders SET order_ref = ? WHERE id = ?");
if ($upRef) {
    $upRef->bind_param("si", $orderRef, $newOrderId);
    $upRef->execute();
    $upRef->close();
}

logActivity($conn, 'new_order', 'New Customer Order', "Order #$orderRef (Qty: $quantity, $payment_method)", $user_id, $newOrderId);

$notifTitle = $isUpi ? 'New UPI Order – Verification Needed' : 'New Customer Order';
$notifMsg = $isUpi
    ? "Order #$orderRef placed via UPI (UTR: $upi_txn_ref). Please verify payment."
    : "A customer has placed Order #$orderRef ($payment_method). Open Customer Orders to view details.";
notifyAllAdmins($conn, $notifTitle, $notifMsg, 'alert', $newOrderId, 'customer_orders');

echo json_encode([
    "status" => "success",
    "message" => $isUpi ? "Payment submitted for verification" : "Order placed successfully",
    "order" => [
        "order_id" => $newOrderId,
        "order_ref" => $orderRef,
        "product_id" => $product_id,
        "product_name" => $productName,
        "quantity" => $quantity,
        "unit" => $unit,
        "unit_price" => $unitPrice,
        "total_amount" => $totalAmount,
        "collection_method" => $collection_method,
        "payment_method" => $payment_method,
        "order_status" => "Booked",
        "payment_status" => $paymentStatus
    ]
]);
exit;
?>
