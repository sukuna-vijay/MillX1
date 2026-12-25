<?php
include "../config/db.php";
header("Content-Type: application/json");

/**
 * ✅ Allow only POST or GET (you can restrict to POST if needed)56789
 */
if ($_SERVER['REQUEST_METHOD'] !== 'GET' && $_SERVER['REQUEST_METHOD'] !== 'POST') {
    echo json_encode([
        "status" => "error",
        "message" => "Invalid request method"
    ]);
    exit;
}

/**
 * ✅ Read Authorization Token from Header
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
 * ✅ Verify token & get user role
 */
$tokenQuery = mysqli_query(
    $conn,
    "SELECT u.id, u.role 
     FROM user_tokens t 
     JOIN users u ON t.user_id = u.id 
     WHERE t.token = '$token'"
);

if (!$tokenQuery || mysqli_num_rows($tokenQuery) === 0) {
    echo json_encode([
        "status" => "error",
        "message" => "Invalid or expired token"
    ]);
    exit;
}

$user = mysqli_fetch_assoc($tokenQuery);

/**
 * ✅ Admin role check
 */
if ($user['role'] !== 'admin') {
    echo json_encode([
        "status" => "error",
        "message" => "Access denied. Admin only"
    ]);
    exit;
}

/**
 * ✅ Fetch dashboard data
 */
$activeMachines   = 0;
$inactiveMachines = 0;

/* Active machines count */
$q1 = mysqli_query(
    $conn,
    "SELECT COUNT(*) AS total FROM machines WHERE LOWER(machine_status) IN ('active', 'running', 'available')"
);
if ($q1) {
    $activeMachines = mysqli_fetch_assoc($q1)['total'];
}

/* Inactive machines count */
$q2 = mysqli_query(
    $conn,
    "SELECT COUNT(*) AS total FROM machines WHERE LOWER(machine_status) NOT IN ('active', 'running', 'available')"
);
if ($q2) {
    $inactiveMachines = mysqli_fetch_assoc($q2)['total'];
}

$totalMachines = (int)$activeMachines + (int)$inactiveMachines;

/* Total stock quantity */
$totalStock = 0;
$qStock = mysqli_query($conn, "SELECT COALESCE(SUM(product_quantity), 0) AS total_stock FROM stock");
if ($qStock) {
    $totalStock = (float)mysqli_fetch_assoc($qStock)['total_stock'];
}

/* Latest / representative price */
$latestPrice = 0;
$priceUnit = "kg";
$qPrice = mysqli_query($conn, "SELECT price, unit FROM prices ORDER BY created_at DESC, product_id DESC LIMIT 1");
if ($qPrice && mysqli_num_rows($qPrice) > 0) {
    $pRow = mysqli_fetch_assoc($qPrice);
    $latestPrice = (float)$pRow['price'];
    if (!empty($pRow['unit'])) {
        $priceUnit = $pRow['unit'];
    }
}

/* Unread new customer order notifications count (dynamic, never static) */
$adminId = (int)$user['id'];
$ordersCount = 0;
$qOrders = mysqli_query(
    $conn,
    "SELECT COUNT(*) AS total
     FROM notifications
     WHERE user_id = $adminId
       AND is_read = 0
       AND title = 'New Customer Order'"
);
if ($qOrders) {
    $ordersCount = (int)mysqli_fetch_assoc($qOrders)['total'];
}

/* Unread notifications count for this admin */
$notificationCount = 0;
$qNotif = mysqli_query($conn, "SELECT COUNT(*) AS total FROM notifications WHERE user_id = $adminId AND is_read = 0");
if ($qNotif) {
    $notificationCount = (int)mysqli_fetch_assoc($qNotif)['total'];
}

/* Recent activity from activity_logs table */
$recentActivity = [];
$qActivity = mysqli_query(
    $conn,
    "SELECT activity_id, activity_type AS type, activity_title AS title, description, created_at
     FROM activity_logs
     ORDER BY created_at DESC, activity_id DESC
     LIMIT 10"
);
if ($qActivity) {
    while ($row = mysqli_fetch_assoc($qActivity)) {
        $recentActivity[] = $row;
    }
}

/**
 * ✅ Final success response
 */
echo json_encode([
    "status" => "success",
    "data" => [
        "active_machines"    => (int)$activeMachines,
        "inactive_machines"  => (int)$inactiveMachines,
        "total_machines"     => $totalMachines,
        "total_stock"        => $totalStock,
        "latest_price"       => $latestPrice,
        "price_unit"         => $priceUnit,
        "orders_count"       => $ordersCount,
        "notification_count" => $notificationCount,
        "recent_activity"    => $recentActivity
    ]
]);
exit;
?>
