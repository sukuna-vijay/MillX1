<?php
include "../config/db.php";
header("Content-Type: application/json");

/**
 * Allow GET or POST
 */
if ($_SERVER['REQUEST_METHOD'] !== 'GET' && $_SERVER['REQUEST_METHOD'] !== 'POST') {
    echo json_encode(["status"=>"error","message"=>"Invalid request method"]);
    exit;
}

/**
 * Read token
 */
$headers = getallheaders();
$authHeader = $headers['Authorization'] ?? $headers['authorization'] ?? '';
$token = (strpos($authHeader, 'Bearer ') === 0) ? substr($authHeader, 7) : trim($authHeader);
$token = mysqli_real_escape_string($conn, $token);

if ($token === '') {
    echo json_encode(["status"=>"error","message"=>"Authorization token required"]);
    exit;
}

/**
 * Check admin
 */
$q = mysqli_query($conn,
    "SELECT u.role 
     FROM user_tokens t 
     JOIN users u ON t.user_id=u.id 
     WHERE t.token='$token'"
);

if (!$q || mysqli_num_rows($q) == 0) {
    echo json_encode(["status"=>"error","message"=>"Invalid token"]);
    exit;
}

$role = mysqli_fetch_assoc($q)['role'];
if ($role !== 'admin') {
    echo json_encode(["status"=>"error","message"=>"Admin only"]);
    exit;
}

/**
 * Fetch orders
 */
$q = mysqli_query($conn,
    "SELECT 
        o.id AS order_id,
        o.order_ref,
        u.name AS user_name,
        u.phone AS user_phone,
        p.product_name,
        p.image,
        COALESCE(NULLIF(o.unit_price, 0), p.price) AS price,
        p.unit,
        o.quantity,
        o.total_amount,
        o.address,
        o.collection_method,
        o.payment_method,
        o.payment_status,
        o.upi_txn_ref,
        o.payment_proof_image,
        o.payment_rejection_reason,
        o.order_status,
        o.created_at
     FROM orders o
     JOIN users u ON o.user_id = u.id
     JOIN prices p ON o.product_id = p.product_id
     WHERE COALESCE(o.admin_hidden, 0) = 0
       AND u.role = 'user'
     ORDER BY o.created_at DESC"
);

$orders = [];
while ($row = mysqli_fetch_assoc($q)) {
    $orders[] = $row;
}

/**
 * Response
 */
echo json_encode([
    "status"=>"success",
    "orders"=>$orders
]);
exit;
?>
