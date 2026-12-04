package com.company.hcm.lifecycle.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "lifecycle_task_dependencies")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LifecycleTaskDependency {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 36)
    private String taskId;

    @Column(nullable = false, length = 36)
    private String dependsOnTaskId;
}
