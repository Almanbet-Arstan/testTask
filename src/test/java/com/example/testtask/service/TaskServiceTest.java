package com.example.testtask.service;

import com.example.testtask.model.Task;
import com.example.testtask.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TaskServiceTest {

    @Mock
    TaskRepository repo;

    @Mock
    JavaMailSender mailSender;

    @Mock
    WebClient.Builder webClientBuilder;

    @InjectMocks
    TaskService svc;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // WebClient mock builder that returns a simple WebClient that returns empty mono for external call
        WebClient wc = WebClient.builder().build();
        when(webClientBuilder.defaultHeader(anyString(), anyString())).thenReturn(webClientBuilder);
        when(webClientBuilder.build()).thenReturn(wc);
        // env mock
        org.springframework.mock.env.MockEnvironment env = new org.springframework.mock.env.MockEnvironment();
        env.setProperty("app.notify.email", "test@example.com");
        svc = new TaskService(repo, webClientBuilder, mailSender, env);
    }

    @Test
    void testCreate() {
        Task t = new Task();
        t.setTitle("test");
        when(repo.save(any())).thenAnswer(invocation -> {
            Task arg = invocation.getArgument(0);
            arg.setId(1L);
            return arg;
        });

        Task saved = svc.create(t);
        assertNotNull(saved.getId());
        verify(repo, times(1)).save(any());
    }

    @Test
    void testGetAll() {
        Task t1 = new Task(); t1.setId(1L); t1.setTitle("a");
        when(repo.findAll()).thenReturn(List.of(t1));
        List<Task> all = svc.getAll();
        assertEquals(1, all.size());
    }

    @Test
    void testUpdate_notFound() {
        when(repo.findById(1L)).thenReturn(Optional.empty());
        Task t = new Task();
        RuntimeException ex = assertThrows(RuntimeException.class, () -> svc.update(1L, t));
        assertTrue(ex.getMessage().contains("Task not found"));
    }
}
