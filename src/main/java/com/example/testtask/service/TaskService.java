package com.example.testtask.service;

import com.example.testtask.model.Task;
import com.example.testtask.repository.TaskRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;
import java.util.Optional;

@Service
public class TaskService {
    private final TaskRepository repo;
    private final WebClient webClient;
    private final JavaMailSender mailSender;
    private final String notifyEmail;

    public TaskService(TaskRepository repo, WebClient.Builder webClientBuilder, JavaMailSender mailSender, org.springframework.core.env.Environment env) {
        this.repo = repo;
        this.webClient = webClientBuilder.defaultHeader(HttpHeaders.USER_AGENT, "TaskServiceClient").build();
        this.mailSender = mailSender;
        this.notifyEmail = env.getProperty("app.notify.email");
    }

    @Cacheable(value = "tasksCache")
    public List<Task> getAll() {
        return repo.findAll();
    }

    public Optional<Task> getById(Long id) {
        return repo.findById(id);
    }

    @CacheEvict(value = "tasksCache", allEntries = true)
    public Task create(Task t) {
        Task saved = repo.save(t);
        webClient.get()
                .uri("https://api.restful-api.dev/objects")
                .retrieve()
                .bodyToMono(String.class)
                .doOnNext(body -> {
                    org.slf4j.LoggerFactory.getLogger(TaskService.class).info("External API response length: {}", body == null ? 0 : body.length());
                })
                .onErrorResume(err -> {
                    org.slf4j.LoggerFactory.getLogger(TaskService.class).error("External API call failed: {}", err.getMessage());
                    return reactor.core.publisher.Mono.empty();
                })
                .subscribe();

        try {
            if (notifyEmail != null && !notifyEmail.isBlank()) {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setTo(notifyEmail);
                msg.setSubject("New Task created: " + saved.getTitle());
                msg.setText("Task created with id: " + saved.getId() + "\nTitle: " + saved.getTitle());
                mailSender.send(msg);
            }
        } catch (Exception ex) {
            org.slf4j.LoggerFactory.getLogger(TaskService.class).error("Failed to send mail: {}", ex.getMessage());
        }

        return saved;
    }

    @CacheEvict(value = "tasksCache", allEntries = true)
    public Task update(Long id, Task t) {
        return repo.findById(id).map(existing -> {
            existing.setTitle(t.getTitle());
            existing.setDescription(t.getDescription());
            existing.setCompleted(t.isCompleted());
            return repo.save(existing);
        }).orElseThrow(() -> new RuntimeException("Task not found: " + id));
    }

    @CacheEvict(value = "tasksCache", allEntries = true)
    public void delete(Long id) {
        repo.deleteById(id);
    }
}
