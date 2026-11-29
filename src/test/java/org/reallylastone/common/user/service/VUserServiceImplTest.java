package org.reallylastone.common.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reallylastone.common.i18n.Messages;
import org.reallylastone.common.user.repository.VUserRepository;

@ExtendWith(MockitoExtension.class)
class VUserServiceImplTest {

    @Mock
    private VUserRepository repository;

    @Mock
    private Messages messages;

    @Test
    void constructor_derivesDeletableMessagesFromUserNotFoundMessage() {
        when(messages.getMessage("user.not.found")).thenReturn("User not found");

        VUserServiceImpl service = new VUserServiceImpl(repository, messages);

        assertEquals("User not found", service.getDeletableMessages().notFound());
        assertSame(repository, service.getRepository());
    }
}
