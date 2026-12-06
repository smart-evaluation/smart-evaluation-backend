ALTER TABLE exam_papers
    ADD COLUMN paper_year INT NULL,
    ADD COLUMN paper_month INT NULL;

CREATE INDEX idx_exam_papers_year_month
    ON exam_papers (paper_year, paper_month);