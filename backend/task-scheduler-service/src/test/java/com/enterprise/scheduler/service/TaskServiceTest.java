package com.enterprise.scheduler.service;

import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.scheduler.domain.dto.TaskDTO;
import com.enterprise.scheduler.domain.entity.Task;
import com.enterprise.scheduler.domain.vo.TaskVO;
import com.enterprise.scheduler.mapper.TaskExecutionMapper;
import com.enterprise.scheduler.mapper.TaskMapper;
import com.enterprise.scheduler.service.impl.TaskServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for TaskService
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TaskService Unit Tests")
class TaskServiceTest {

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private TaskExecutionMapper taskExecutionMapper;

    @Mock
    private Scheduler scheduler;

    @InjectMocks
    private TaskServiceImpl taskService;

    private TaskDTO validTaskDTO;

    @BeforeEach
    void setUp() {
        validTaskDTO = new TaskDTO();
        validTaskDTO.setName("Test Task");
        validTaskDTO.setDescription("Test task description");
        validTaskDTO.setType("WORKFLOW");
        validTaskDTO.setPriority(5);
        validTaskDTO.setMaxRetries(3);
    }

    @Test
    @DisplayName("Should create task successfully")
    void createTask_WithValidDTO_ReturnsTaskVO() {
        // Given
        when(taskMapper.insert(any(Task.class))).thenReturn(1);

        // When
        TaskVO result = taskService.createTask(validTaskDTO, 1L);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Test Task");
        assertThat(result.getStatus()).isEqualTo("PENDING");

        verify(taskMapper).insert(argThat(task ->
                task.getName().equals("Test Task") &&
                task.getCreatorId().equals(1L) &&
                task.getStatus().equals("PENDING")
        ));
    }

    @Test
    @DisplayName("Should create scheduled task with cron expression")
    void createTask_WithCronExpression_SchedulesTask() throws SchedulerException {
        // Given
        validTaskDTO.setType("SCHEDULED");
        validTaskDTO.setSchedule("0 0 9 * * ?"); // Every day at 9 AM

        when(taskMapper.insert(any(Task.class))).thenReturn(1);
        when(scheduler.scheduleJob(any(), any())).thenReturn(null);

        // When
        TaskVO result = taskService.createTask(validTaskDTO, 1L);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getNextExecutionTime()).isNotNull();
    }

    @Test
    @DisplayName("Should throw exception for invalid cron expression")
    void createTask_WithInvalidCron_ThrowsBusinessException() {
        // Given
        validTaskDTO.setType("SCHEDULED");
        validTaskDTO.setSchedule("invalid cron");

        // When & Then
        assertThatThrownBy(() -> taskService.createTask(validTaskDTO, 1L))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Should update task successfully")
    void updateTask_WithExistingTask_ReturnsUpdatedVO() {
        // Given
        Task existingTask = new Task();
        existingTask.setId(1L);
        existingTask.setName("Old Name");
        existingTask.setStatus("PENDING");
        existingTask.setType("WORKFLOW");

        validTaskDTO.setName("Updated Task");

        when(taskMapper.selectById(1L)).thenReturn(existingTask);
        when(taskMapper.updateById(any(Task.class))).thenReturn(1);

        // When
        TaskVO result = taskService.updateTask(1L, validTaskDTO);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Updated Task");

        verify(taskMapper).updateById(any(Task.class));
    }

    @Test
    @DisplayName("Should throw exception when updating non-existent task")
    void updateTask_WithNonExistentTask_ThrowsBusinessException() {
        // Given
        when(taskMapper.selectById(999L)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> taskService.updateTask(999L, validTaskDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not found");
    }

    @Test
    @DisplayName("Should delete task successfully")
    void deleteTask_WithExistingTask_DeletesSuccessfully() throws SchedulerException {
        // Given
        Task existingTask = new Task();
        existingTask.setId(1L);
        existingTask.setName("Task to Delete");
        existingTask.setType("SCHEDULED");

        when(taskMapper.selectById(1L)).thenReturn(existingTask);
        when(taskMapper.deleteById(1L)).thenReturn(1);
        when(scheduler.deleteJob(any())).thenReturn(true);

        // When
        taskService.deleteTask(1L);

        // Then
        verify(taskMapper).deleteById(1L);
    }

    @Test
    @DisplayName("Should throw exception when deleting non-existent task")
    void deleteTask_WithNonExistentTask_ThrowsBusinessException() {
        // Given
        when(taskMapper.selectById(999L)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> taskService.deleteTask(999L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not found");
    }

    @Test
    @DisplayName("Should get task by ID")
    void getTaskById_WithExistingTask_ReturnsTaskVO() {
        // Given
        Task existingTask = new Task();
        existingTask.setId(1L);
        existingTask.setName("Test Task");
        existingTask.setStatus("PENDING");
        existingTask.setType("WORKFLOW");

        when(taskMapper.selectById(1L)).thenReturn(existingTask);

        // When
        TaskVO result = taskService.getTaskById(1L);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Test Task");
    }

    @Test
    @DisplayName("Should throw exception for non-existent task")
    void getTaskById_WithNonExistentTask_ThrowsBusinessException() {
        // Given
        when(taskMapper.selectById(999L)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> taskService.getTaskById(999L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not found");
    }
}
