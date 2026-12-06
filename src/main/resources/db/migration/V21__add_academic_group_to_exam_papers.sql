
ALTER TABLE exam_papers
    ADD COLUMN academic_group_id BIGINT NULL;

ALTER TABLE exam_papers
    ADD CONSTRAINT fk_exam_papers_academic_group
        FOREIGN KEY (academic_group_id)
        REFERENCES academic_groups(id);

CREATE INDEX idx_exam_papers_academic_group
    ON exam_papers(academic_group_id);
