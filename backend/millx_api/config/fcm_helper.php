<?php
/**
 * Shared Notification & Firebase Cloud Messaging (HTTP v1) helper for MillX.
 *
 * Service account credentials must be placed on the PHP server at:
 *   backend/millx_api/config/firebase_service_account.json
 * Never place Firebase private keys inside the Android app.
 */

function getFcmAccessToken($serviceAccountPath) {
    static $cached = null;
    static $checked = false;
    if ($checked) {
        return $cached;
    }
    $checked = true;
    if (!file_exists($serviceAccountPath)) {
        return null;
    }
    $sa = json_decode(file_get_contents($serviceAccountPath), true);
    if (!is_array($sa) || empty($sa['client_email']) || empty($sa['private_key']) || empty($sa['project_id'])) {
        return null;
    }

    $now = time();
    $header = rtrim(strtr(base64_encode(json_encode(['alg' => 'RS256', 'typ' => 'JWT'])), '+/', '-_'), '=');
    $claim  = rtrim(strtr(base64_encode(json_encode([
        'iss'   => $sa['client_email'],
        'scope' => 'https://www.googleapis.com/auth/firebase.messaging',
        'aud'   => 'https://oauth2.googleapis.com/token',
        'iat'   => $now,
        'exp'   => $now + 3600
    ])), '+/', '-_'), '=');

    $signingInput = $header . '.' . $claim;
    $signature = '';
    if (!openssl_sign($signingInput, $signature, $sa['private_key'], OPENSSL_ALGO_SHA256)) {
        return null;
    }
    $jwt = $signingInput . '.' . rtrim(strtr(base64_encode($signature), '+/', '-_'), '=');

    $ch = curl_init('https://oauth2.googleapis.com/token');
    curl_setopt($ch, CURLOPT_POST, true);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_TIMEOUT, 8);
    curl_setopt($ch, CURLOPT_POSTFIELDS, http_build_query([
        'grant_type' => 'urn:ietf:params:oauth:grant-type:jwt-bearer',
        'assertion'  => $jwt
    ]));
    $resp = curl_exec($ch);
    curl_close($ch);

    $data = json_decode($resp, true);
    if (!empty($data['access_token'])) {
        return ['access_token' => $data['access_token'], 'project_id' => $sa['project_id']];
    }
    return null;
}

function sendFcmPushToToken($conn, $auth, $fcmToken, $title, $message, $type, $relatedId = null, $targetScreen = '') {
    if (!$auth || empty($fcmToken)) {
        return false;
    }
    $url = "https://fcm.googleapis.com/v1/projects/{$auth['project_id']}/messages:send";
    $payload = [
        'message' => [
            'token' => $fcmToken,
            'notification' => [
                'title' => $title,
                'body'  => $message
            ],
            'data' => [
                'title' => $title,
                'message' => $message,
                'type' => (string)$type,
                'related_record_id' => (string)($relatedId ?? ''),
                'target_screen' => (string)$targetScreen
            ],
            'android' => [
                'priority' => 'high',
                'notification' => [
                    'channel_id' => 'millx_notifications'
                ]
            ]
        ]
    ];

    $ch = curl_init($url);
    curl_setopt($ch, CURLOPT_POST, true);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_CONNECTTIMEOUT, 2);
    curl_setopt($ch, CURLOPT_TIMEOUT, 3);
    curl_setopt($ch, CURLOPT_HTTPHEADER, [
        'Authorization: Bearer ' . $auth['access_token'],
        'Content-Type: application/json'
    ]);
    curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($payload));
    $resp = curl_exec($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    // Clean up expired/unregistered tokens
    if ($httpCode === 404 || $httpCode === 400) {
        $respData = json_decode($resp, true);
        $errJson = json_encode($respData);
        if (strpos($errJson, 'UNREGISTERED') !== false || strpos($errJson, 'INVALID_ARGUMENT') !== false) {
            $stmt = $conn->prepare("DELETE FROM fcm_tokens WHERE fcm_token = ?");
            if ($stmt) {
                $stmt->bind_param("s", $fcmToken);
                $stmt->execute();
                $stmt->close();
            }
        }
        return false;
    }
    return ($httpCode >= 200 && $httpCode < 300);
}

function createNotificationAndPush($conn, $userId, $role, $title, $message, $type = 'system', $relatedId = null, $targetScreen = '') {
    $dbType = in_array($type, ['alert', 'stock', 'system']) ? $type : 'system';
    $rid = $relatedId !== null ? intval($relatedId) : null;
    $uid = intval($userId);

    $stmt = $conn->prepare(
        "INSERT INTO notifications (user_id, recipient_role, title, message, type, related_record_id, is_read)
         VALUES (?, ?, ?, ?, ?, ?, 0)"
    );
    if ($stmt) {
        $stmt->bind_param("issssi", $uid, $role, $title, $message, $dbType, $rid);
        $stmt->execute();
        $stmt->close();
    }

    $saPath = __DIR__ . '/firebase_service_account.json';
    $auth = getFcmAccessToken($saPath);
    if (!$auth) {
        return ['saved' => true, 'push_sent' => false, 'reason' => 'firebase_service_account.json not configured'];
    }

    $tokStmt = $conn->prepare("SELECT fcm_token FROM fcm_tokens WHERE user_id = ?");
    if (!$tokStmt) {
        return ['saved' => true, 'push_sent' => false];
    }
    $tokStmt->bind_param("i", $uid);
    $tokStmt->execute();
    $res = $tokStmt->get_result();
    $sentCount = 0;
    while ($row = $res->fetch_assoc()) {
        if (sendFcmPushToToken($conn, $auth, $row['fcm_token'], $title, $message, $type, $relatedId, $targetScreen)) {
            $sentCount++;
        }
    }
    $tokStmt->close();
    return ['saved' => true, 'push_sent' => $sentCount > 0, 'sent_count' => $sentCount];
}

function notifyAllAdmins($conn, $title, $message, $type = 'alert', $relatedId = null, $targetScreen = 'customer_orders') {
    $q = mysqli_query($conn, "SELECT id FROM users WHERE role = 'admin' AND status = 1");
    if (!$q) return;
    while ($row = mysqli_fetch_assoc($q)) {
        createNotificationAndPush($conn, $row['id'], 'admin', $title, $message, $type, $relatedId, $targetScreen);
    }
}

function notifyAllCustomers($conn, $title, $message, $type = 'system', $relatedId = null, $targetScreen = 'user_home') {
    $q = mysqli_query($conn, "SELECT id FROM users WHERE role = 'user' AND status = 1");
    if (!$q) return;
    while ($row = mysqli_fetch_assoc($q)) {
        createNotificationAndPush($conn, $row['id'], 'user', $title, $message, $type, $relatedId, $targetScreen);
    }
}
?>
