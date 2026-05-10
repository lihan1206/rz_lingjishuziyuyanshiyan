package com.lingji.languagelab.service;

import com.lingji.languagelab.domain.Role;
import com.lingji.languagelab.domain.Submission;
import com.lingji.languagelab.domain.Task;
import com.lingji.languagelab.domain.User;
import com.lingji.languagelab.repository.LearningRecordRepository;
import com.lingji.languagelab.repository.SubmissionRepository;
import com.lingji.languagelab.repository.TaskRepository;
import com.lingji.languagelab.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class SeedService implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(SeedService.class);

    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final SubmissionRepository submissionRepository;
    private final LearningRecordRepository learningRecordRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("检测到已有业务数据，跳过初始化");
            return;
        }
        log.info("开始初始化演示数据");
        User admin = createUser("admin", "123456", "系统管理员", Role.ADMIN);
        User teacher = createUser("teacher1", "123456", "英语张老师", Role.TEACHER);
        User student = createUser("student1", "123456", "李同学", Role.STUDENT);
        User student2 = createUser("student2", "123456", "王同学", Role.STUDENT);

        Path taskNote = fileStorageService.ensureTextFile("task-attachments", "welcome-note.txt", "请认真朗读以下内容：春眠不觉晓，处处闻啼鸟。");

        Task task1 = new Task();
        task1.setTitle("第一课：基础朗读练习");
        task1.setDescription("请按照标准语速朗读课文内容，注意停连和重音。");
        task1.setTeacher(teacher);
        task1.setDueAt(LocalDateTime.now().plusDays(5));
        task1.setAttachmentUrl("/files/task-attachments/" + taskNote.getFileName());
        task1.setAttachmentName("朗读材料.txt");
        taskRepository.save(task1);

        Task task2 = new Task();
        task2.setTitle("第二课：情景对话练习");
        task2.setDescription("围绕校园生活完成一段两人对话录音，时长不少于 30 秒。");
        task2.setTeacher(teacher);
        task2.setDueAt(LocalDateTime.now().plusDays(7));
        taskRepository.save(task2);

        var audioBytes = createDemoWav();
        Path audioFile = fileStorageService.ensureBinaryFile("submissions", "demo-audio.wav", audioBytes);

        Submission submission = new Submission();
        submission.setTask(task1);
        submission.setStudent(student);
        submission.setAudioUrl("/files/submissions/" + audioFile.getFileName());
        submission.setAudioName("示例录音.wav");
        submission.setStudentComment("请老师帮我看看发音是否自然。");
        submission.setScore(4);
        submission.setComment("整体发音清晰，语调自然，继续加强停顿控制。");
        submissionRepository.save(submission);

        var record = new com.lingji.languagelab.domain.LearningRecord();
        record.setStudent(student);
        record.setTask(task1);
        record.setScore(4);
        learningRecordRepository.save(record);

        log.info("演示数据初始化完成");
    }

    private User createUser(String username, String password, String name, Role role) {
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setName(name);
        user.setRole(role);
        user.setEnabled(true);
        return userRepository.save(user);
    }

    private byte[] createDemoWav() {
        // 1 秒静音 WAV，保证是可播放的真实音频文件。
        int sampleRate = 8000;
        int durationSeconds = 1;
        int numSamples = sampleRate * durationSeconds;
        byte[] data = new byte[44 + numSamples * 2];
        // RIFF header
        writeAscii(data, 0, "RIFF");
        writeIntLE(data, 4, 36 + numSamples * 2);
        writeAscii(data, 8, "WAVE");
        writeAscii(data, 12, "fmt ");
        writeIntLE(data, 16, 16);
        writeShortLE(data, 20, (short) 1);
        writeShortLE(data, 22, (short) 1);
        writeIntLE(data, 24, sampleRate);
        writeIntLE(data, 28, sampleRate * 2);
        writeShortLE(data, 32, (short) 2);
        writeShortLE(data, 34, (short) 16);
        writeAscii(data, 36, "data");
        writeIntLE(data, 40, numSamples * 2);
        return data;
    }

    private void writeAscii(byte[] buffer, int offset, String value) {
        for (int i = 0; i < value.length(); i++) {
            buffer[offset + i] = (byte) value.charAt(i);
        }
    }

    private void writeIntLE(byte[] buffer, int offset, int value) {
        buffer[offset] = (byte) (value & 0xff);
        buffer[offset + 1] = (byte) ((value >> 8) & 0xff);
        buffer[offset + 2] = (byte) ((value >> 16) & 0xff);
        buffer[offset + 3] = (byte) ((value >> 24) & 0xff);
    }

    private void writeShortLE(byte[] buffer, int offset, short value) {
        buffer[offset] = (byte) (value & 0xff);
        buffer[offset + 1] = (byte) ((value >> 8) & 0xff);
    }
}
