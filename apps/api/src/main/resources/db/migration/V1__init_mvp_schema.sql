CREATE TABLE vocabulary_terms (
    id BIGSERIAL PRIMARY KEY,
    word VARCHAR(120) NOT NULL,
    phonetic VARCHAR(120),
    part_of_speech VARCHAR(60),
    level VARCHAR(30),
    meaning_vi TEXT,
    example_sentence TEXT,
    example_meaning_vi TEXT,
    topic VARCHAR(80),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE practice_questions (
    id BIGSERIAL PRIMARY KEY,
    skill VARCHAR(20) NOT NULL,
    title VARCHAR(255) NOT NULL,
    prompt TEXT NOT NULL,
    passage TEXT,
    audio_url TEXT,
    difficulty VARCHAR(40),
    explanation TEXT,
    correct_option_key VARCHAR(4) NOT NULL
);

CREATE TABLE practice_options (
    id BIGSERIAL PRIMARY KEY,
    question_id BIGINT NOT NULL REFERENCES practice_questions(id) ON DELETE CASCADE,
    option_key VARCHAR(4) NOT NULL,
    option_text TEXT NOT NULL,
    CONSTRAINT uq_practice_option UNIQUE (question_id, option_key)
);

CREATE INDEX idx_practice_questions_skill ON practice_questions(skill);

INSERT INTO vocabulary_terms (word, phonetic, part_of_speech, level, meaning_vi, example_sentence, example_meaning_vi, topic)
VALUES
('allocate', '/ˈæl.ə.keɪt/', 'verb', 'B1', 'phân bổ', 'The manager allocated more time for customer support training.', 'Quản lý phân bổ thêm thời gian cho việc đào tạo hỗ trợ khách hàng.', 'Workplace'),
('invoice', '/ˈɪn.vɔɪs/', 'noun', 'A2', 'hóa đơn', 'Please send the invoice to the accounting department by Friday.', 'Vui lòng gửi hóa đơn cho phòng kế toán trước thứ Sáu.', 'Business'),
('reschedule', '/ˌriːˈskedʒ.uːl/', 'verb', 'B1', 'sắp xếp lại lịch', 'The interview was rescheduled because the director was traveling.', 'Buổi phỏng vấn được đổi lịch vì giám đốc đang đi công tác.', 'Meetings'),
('inventory', '/ˈɪn.vən.tɔːr.i/', 'noun', 'B1', 'hàng tồn kho', 'The warehouse team checks inventory every Monday morning.', 'Đội kho kiểm tra hàng tồn kho vào mỗi sáng thứ Hai.', 'Operations'),
('approve', '/əˈpruːv/', 'verb', 'A2', 'phê duyệt', 'The finance team approved the travel request yesterday.', 'Nhóm tài chính đã phê duyệt yêu cầu công tác hôm qua.', 'Administration'),
('candidate', '/ˈkæn.dɪ.dət/', 'noun', 'B1', 'ứng viên', 'Each candidate must complete a short writing test.', 'Mỗi ứng viên phải hoàn thành một bài viết ngắn.', 'Recruitment');

INSERT INTO practice_questions (skill, title, prompt, passage, difficulty, explanation, correct_option_key)
VALUES
('READING', 'Office Notice', 'What should employees do before 5 P.M.?', 'All employees must submit their updated contact information to Human Resources before 5 P.M. today. The information will be used for the new emergency notification system.', 'Easy', 'The notice says employees must submit updated contact information before 5 P.M.', 'B'),
('READING', 'Short Email', 'Why did Ms. Lee write the email?', 'Dear team, the client meeting originally scheduled for Thursday has been moved to Friday at 10 A.M. Please review the attached proposal before the meeting.', 'Easy', 'The email informs the team that the meeting has been moved.', 'A');

INSERT INTO practice_options (question_id, option_key, option_text)
VALUES
(1, 'A', 'Call the emergency center'),
(1, 'B', 'Submit updated contact information'),
(1, 'C', 'Meet with Human Resources'),
(1, 'D', 'Install a notification app'),
(2, 'A', 'To announce a schedule change'),
(2, 'B', 'To request a new proposal'),
(2, 'C', 'To cancel a client meeting'),
(2, 'D', 'To introduce a new client');

INSERT INTO practice_questions (skill, title, prompt, audio_url, difficulty, explanation, correct_option_key)
VALUES
('LISTENING', 'Short Listening Response', 'Mark your answer: Where is the nearest copy room?', '/audio/sample-copy-room.mp3', 'Easy', 'The best response gives a location.', 'C'),
('LISTENING', 'Short Listening Response', 'Mark your answer: When will the shipment arrive?', '/audio/sample-shipment.mp3', 'Easy', 'The best response gives a time.', 'A');

INSERT INTO practice_options (question_id, option_key, option_text)
VALUES
(3, 'A', 'Yes, I copied it yesterday.'),
(3, 'B', 'It is very affordable.'),
(3, 'C', 'It is beside the reception desk.'),
(3, 'D', 'About twenty copies.'),
(4, 'A', 'By tomorrow afternoon.'),
(4, 'B', 'The shipping label is blue.'),
(4, 'C', 'At the central warehouse.'),
(4, 'D', 'No, I have not read it.');
