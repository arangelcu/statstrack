package dev.statstrack.model;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repositories of the model/stats module. */
public final class Repos {
    private Repos() {}

    public interface Models extends JpaRepository<StatModel, Long> {
        List<StatModel> findAllByOrderByCode();
        boolean existsByCode(String code);
    }
    public interface Versions extends JpaRepository<ModelVersion, Long> {
        List<ModelVersion> findByModelIdOrderByNumberDesc(Long modelId);
        Optional<ModelVersion> findFirstByModelIdAndStatusOrderByNumberDesc(Long modelId, Enums.VersionStatus status);
    }
    public interface Rows extends JpaRepository<ModelRow, Long> {
        List<ModelRow> findByVersionIdOrderBySortOrder(Long versionId);
        void deleteByVersionId(Long versionId);
        /** Detaches children from their parents so the rows of a version can be deleted in any order. */
        @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
        @org.springframework.data.jpa.repository.Query("update ModelRow r set r.parentId = null where r.versionId = :versionId")
        void clearParents(@org.springframework.data.repository.query.Param("versionId") Long versionId);
    }
    public interface Columns extends JpaRepository<ModelColumn, Long> {
        List<ModelColumn> findByVersionIdOrderBySortOrder(Long versionId);
        void deleteByVersionId(Long versionId);
    }
    public interface Assignments extends JpaRepository<Assignment, Long> {
        List<Assignment> findByModelId(Long modelId);
        Optional<Assignment> findByModelIdAndEntityId(Long modelId, Long entityId);
        List<Assignment> findByEntityIdIn(Collection<Long> entityIds);
    }
    public interface Periods extends JpaRepository<Period, Long> {
        List<Period> findByModelIdOrderByStartDateDesc(Long modelId);
        boolean existsByModelIdAndLabel(Long modelId, String label);
    }
    public interface Submissions extends JpaRepository<Submission, Long> {
        Optional<Submission> findByPeriodIdAndEntityId(Long periodId, Long entityId);
        List<Submission> findByPeriodId(Long periodId);
    }
    public interface Cells extends JpaRepository<CellValue, Long> {
        List<CellValue> findBySubmissionId(Long submissionId);
        List<CellValue> findBySubmissionIdIn(Collection<Long> submissionIds);
    }

    public interface Records extends JpaRepository<SubmissionRecord, Long> {
        List<SubmissionRecord> findBySubmissionIdOrderByPosition(Long submissionId);
        List<SubmissionRecord> findBySubmissionIdIn(Collection<Long> submissionIds);
        void deleteBySubmissionId(Long submissionId);
    }
    public interface RecordValues extends JpaRepository<RecordValue, Long> {
        List<RecordValue> findByRecordIdIn(Collection<Long> recordIds);
        void deleteByRecordIdIn(Collection<Long> recordIds);
    }
}
