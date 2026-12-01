-- 그룹 유형: 반(CLASS), 스터디(STUDY), 학교(SCHOOL)
-- 지금까지의 그룹은 모두 학생끼리 만든 스터디 그룹이므로 STUDY로 채운다.
-- 무중단 배포 중에는 유형을 모르는 이전 버전도 그룹을 만들 수 있으므로 기본값을 남겨 둔다
ALTER TABLE tbl_groups ADD COLUMN type character varying(255) NOT NULL DEFAULT 'STUDY';
ALTER TABLE tbl_groups ADD CONSTRAINT tbl_groups_type_check CHECK (type IN ('CLASS', 'STUDY', 'SCHOOL'));
