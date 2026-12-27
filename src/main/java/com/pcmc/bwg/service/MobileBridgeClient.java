package com.pcmc.bwg.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Tuple;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reverse direction of the mobile backend's AdminBridgeClient: when admin
 * marks a survey Completed/Rejected, writes that status straight into the
 * mobile backend's own "surveys" row for the same survey - no API call, no
 * change to the mobile codebase. This works specifically because both
 * backends share one physical PostgreSQL database; "surveys" (mobile's own
 * table) and "bwg_survey" (admin's own table) are different tables in that
 * same database, so without this, admin's status change only ever touched
 * bwg_survey and the submitting officer's app kept showing whatever status
 * it last had.
 *
 * Deliberately a plain native UPDATE rather than a mapped JPA entity: admin
 * has no reason to otherwise read/write mobile's surveys table, so this
 * stays a single narrow write instead of pulling in mobile's full schema.
 */
@Service
public class MobileBridgeClient {

    private static final Logger log = LoggerFactory.getLogger(MobileBridgeClient.class);

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public void pushStatusUpdate(String mobileSurveyId, String mobileStatus) {
        if (mobileSurveyId == null || mobileSurveyId.isBlank()) {
            return;
        }
        try {
            int updated = entityManager.createNativeQuery(
                            "UPDATE surveys SET status = :status, updated_at = now() WHERE id = :id")
                    .setParameter("status", mobileStatus)
                    .setParameter("id", mobileSurveyId)
                    .executeUpdate();
            if (updated == 0) {
                log.warn("No mobile survey row found to update status for mobileSurveyId={} (status={})",
                        mobileSurveyId, mobileStatus);
            } else {
                log.info("Updated mobile survey status to '{}' for mobileSurveyId={}", mobileStatus, mobileSurveyId);
            }
        } catch (RuntimeException ex) {
            // Best-effort: an admin status update must never fail or roll back
            // because the shared "surveys" table happens to be unreachable.
            log.error("Failed to update mobile survey status for mobileSurveyId={}", mobileSurveyId, ex);
        }
    }

    /**
     * Reads the officer-side waste-visit progress ("pending" until 3
     * waste-visit entries are completed, then "approved") straight from the
     * mobile backend's own "surveys" table for display in the admin Reports
     * screen - best-effort, same reasoning as pushStatusUpdate: a lookup
     * failure here must never break the Reports page.
     */
    @Transactional(readOnly = true)
    public Map<String, String> getVisitStatuses(Collection<String> mobileSurveyIds) {
        if (mobileSurveyIds == null || mobileSurveyIds.isEmpty()) {
            return Map.of();
        }
        try {
            List<Tuple> rows = entityManager.createNativeQuery(
                            "SELECT id, status FROM surveys WHERE id IN (:ids)", Tuple.class)
                    .setParameter("ids", mobileSurveyIds)
                    .getResultList();
            Map<String, String> result = new HashMap<>();
            for (Tuple row : rows) {
                result.put((String) row.get(0), (String) row.get(1));
            }
            return result;
        } catch (RuntimeException ex) {
            log.error("Failed to read mobile visit statuses for {} survey id(s)", mobileSurveyIds.size(), ex);
            return Map.of();
        }
    }
}
