<?php
include "../config/db.php";
header("Content-Type: application/json");

/**
 * ✅ Allow only GET or POST
 */
if ($_SERVER['REQUEST_METHOD'] !== 'GET' && $_SERVER['REQUEST_METHOD'] !== 'POST') {
    echo json_encode([
        "status" => "error",
        "message" => "Invalid request method"
    ]);
    exit;
}

/**
 * ✅ Read Authorization token
 */
$headers = getallheaders();
$authHeader = $headers['Authorization'] ?? $headers['authorization'] ?? '';
$token = (strpos($authHeader, 'Bearer ') === 0) ? substr($authHeader, 7) : trim($authHeader);
$token = mysqli_real_escape_string($conn, $token);

/**
 * ✅ Token validation
 */
if ($token === '') {
    echo json_encode([
        "status" => "error",
        "message" => "Authorization token required"
    ]);
    exit;
}

/**
 * ✅ Verify token (user/admin allowed)
 */
$tokenQuery = mysqli_query(
    $conn,
    "SELECT user_id 
     FROM user_tokens 
     WHERE token = '$token'"
);

if (!$tokenQuery || mysqli_num_rows($tokenQuery) === 0) {
    echo json_encode([
        "status" => "error",
        "message" => "Invalid or expired token"
    ]);
    exit;
}

/**
 * ✅ Fetch products (prices + optional stock)
 */
$productQuery = mysqli_query(
    $conn,
    "SELECT 
        p.product_id AS product_id,
        p.machine_id,
        p.product_name,
        p.price,
        p.unit,
        p.description,
        p.image,
        IFNULL(s.product_quantity, 0) AS available_stock
     FROM prices p
     LEFT JOIN stock s ON p.product_id = s.product_id
     ORDER BY p.product_id DESC"
);

$products = [];

if ($productQuery) {
    while ($row = mysqli_fetch_assoc($productQuery)) {
        $products[] = $row;
    }
}

/**
 * ✅ Success response
 */
echo json_encode([
    "status" => "success",
    "products" => $products
]);
exit;
?>
