package org.reallylastone.common.permission.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reallylastone.common.permission.repository.VUserPermissionRepository;

@ExtendWith(MockitoExtension.class)
class VUserPermissionServiceImplTest {

    @Mock
    private VUserPermissionRepository repository;

    private VUserPermissionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new VUserPermissionServiceImpl(repository);
    }

    @Test
    void findPermissionsByUserId_returnsRepositoryResult() {
        when(repository.findByUserId("user-1")).thenReturn(List.of("PERM_A", "PERM_B"));

        assertEquals(List.of("PERM_A", "PERM_B"), service.findPermissionsByUserId("user-1"));
    }
}
