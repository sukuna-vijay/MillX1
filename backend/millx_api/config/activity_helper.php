<?php
/**
 * Shared activity logging helper for MillX.
 * Inserts a record into activity_logs only after the primary DB operation succeeds.
 */
function logActivity($conn, $type, $title, $description = '', $performedBy = null, $relatedRecordId = null) {
    if (!$conn) {
        return false;
    }
    $stmt = $conn->prepare(
        "INSERT INTO activity_logs (activity_type, activity_title, description, performed_by, related_record_id)
         VALUES (?, ?, ?, ?, ?)"
    );
    if (!$stmt) {
        return false;
    }
    $pid = $performedBy !== null ? intval($performedBy) : null;
    $rid = $relatedRecordId !== null ? intval($relatedRecordId) : null;
    $stmt->bind_param("sssii", $type, $title, $description, $pid, $rid);
    $ok = $stmt->execute();
    $stmt->close();
    return $ok;
}
?>
