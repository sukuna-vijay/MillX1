<?php
include "../config/db.php";
include "../config/activity_helper.php";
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

$curRes = mysqli_query($conn, "SELECT business_name, upi_id, qr_image, upi_enabled, cash_enabled FROM payment_settings WHERE id = 1 LIMIT 1");
$cur = ($curRes && mysqli_num_rows($curRes) > 0) ? mysqli_fetch_assoc($curRes) : [
    'business_name' => 'M.R.R Rice Mill',
    'upi_id' => '',
    'qr_image' => '',
    'upi_enabled' => 0,
    'cash_enabled' => 1
];

$businessName = trim($_POST['business_name'] ?? $cur['business_name']);
$upiId = trim($_POST['upi_id'] ?? $cur['upi_id']);
$upiEnabled = isset($_POST['upi_enabled']) ? intval($_POST['upi_enabled']) : intval($cur['upi_enabled']);
$cashEnabled = isset($_POST['cash_enabled']) ? intval($_POST['cash_enabled']) : intval($cur['cash_enabled']);
$removeQr = isset($_POST['remove_qr']) && intval($_POST['remove_qr']) === 1;

if ($businessName === '') {
    echo json_encode(["status" => "error", "message" => "Business / Account Holder Name is required"]);
    exit;
}

if ($upiId !== '' && !preg_match('/^[a-zA-Z0-9.\-_]{2,256}@[a-zA-Z]{2,64}$/', $upiId)) {
    echo json_encode(["status" => "error", "message" => "Please enter a valid UPI ID (e.g. merchant@okaxis)"]);
    exit;
}

$qrPath = $cur['qr_image'];
if ($removeQr) {
    $qrPath = '';
}

if (isset($_FILES['qr_image']) && $_FILES['qr_image']['error'] === UPLOAD_ERR_OK) {
    $fileTmp = $_FILES['qr_image']['tmp_name'];
    $fileSize = intval($_FILES['qr_image']['size']);
    if ($fileSize > 5 * 1024 * 1024) {
        echo json_encode(["status" => "error", "message" => "QR image must be under 5 MB"]);
        exit;
    }
    $finfo = finfo_open(FILEINFO_MIME_TYPE);
    $mime = finfo_file($finfo, $fileTmp);
    finfo_close($finfo);
    $allowed = ['image/jpeg' => 'jpg', 'image/png' => 'png', 'image/webp' => 'webp'];
    if (!isset($allowed[$mime])) {
        echo json_encode(["status" => "error", "message" => "Only JPG, PNG, or WEBP QR images are allowed"]);
        exit;
    }
    $ext = $allowed[$mime];
    $uploadDir = __DIR__ . '/../uploads/qr/';
    if (!is_dir($uploadDir)) {
        mkdir($uploadDir, 0777, true);
    }
    $fileName = 'merchant_qr_' . time() . '_' . mt_rand(1000, 9999) . '.' . $ext;
    if (!move_uploaded_file($fileTmp, $uploadDir . $fileName)) {
        echo json_encode(["status" => "error", "message" => "Failed to save QR image"]);
        exit;
    }
    $qrPath = 'uploads/qr/' . $fileName;
}

if ($upiEnabled === 1 && ($upiId === '' || $qrPath === '')) {
    echo json_encode(["status" => "error", "message" => "UPI ID and QR Code image are required to enable UPI Payment"]);
    exit;
}

if ($upiEnabled === 0 && $cashEnabled === 0) {
    echo json_encode(["status" => "error", "message" => "At least one payment method must be enabled"]);
    exit;
}

$stmt = $conn->prepare("UPDATE payment_settings SET business_name = ?, upi_id = ?, qr_image = ?, upi_enabled = ?, cash_enabled = ? WHERE id = 1");
if (!$stmt) {
    echo json_encode(["status" => "error", "message" => "Database prepare error"]);
    exit;
}
$stmt->bind_param("sssii", $businessName, $upiId, $qrPath, $upiEnabled, $cashEnabled);
if (!$stmt->execute()) {
    echo json_encode(["status" => "error", "message" => "Failed to update payment settings"]);
    $stmt->close();
    exit;
}
$stmt->close();

logActivity($conn, 'payment_settings', 'Payment Settings Updated', "Merchant: $businessName", $adminId, 1);

echo json_encode([
    "status" => "success",
    "message" => "Payment settings saved successfully",
    "settings" => [
        "business_name" => $businessName,
        "upi_id" => $upiId,
        "qr_image" => $qrPath,
        "upi_enabled" => $upiEnabled,
        "cash_enabled" => $cashEnabled,
        "upi_configured" => ($upiId !== '' && $qrPath !== '')
    ]
]);
exit;
?>
