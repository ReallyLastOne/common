package org.reallylastone.common.utils;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.reallylastone.common.exception.ResourceNotFoundException;
import org.reallylastone.common.model.HasUserId;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

class UtilsTest {

    private MockedStatic<UserUtils> userUtils;

    @BeforeEach
    void setUp() {
        userUtils = Mockito.mockStatic(UserUtils.class);
    }

    @AfterEach
    void tearDown() {
        userUtils.close();
    }

    @Test
    void ensureUserAccess_returnsEntity_whenUserIdMatchesCurrentUser() {
        userUtils.when(UserUtils::getCurrentUserId).thenReturn("user-1");
        FakeUserOwned entity = new FakeUserOwned("user-1");

        assertSame(entity, Utils.ensureUserAccess(Optional.of(entity)));
    }

    @Test
    void ensureUserAccess_throwsResourceNotFound_whenUserIdDoesNotMatchCurrentUser() {
        userUtils.when(UserUtils::getCurrentUserId).thenReturn("user-1");
        FakeUserOwned entity = new FakeUserOwned("someone-else");

        assertThrows(ResourceNotFoundException.class,
                () -> Utils.ensureUserAccess(Optional.of(entity)));
    }

    @Test
    void ensureUserAccess_throwsResourceNotFound_whenOptionalIsEmpty() {
        userUtils.when(UserUtils::getCurrentUserId).thenReturn("user-1");

        assertThrows(ResourceNotFoundException.class, () -> Utils.ensureUserAccess(Optional.empty()));
    }

    @Test
    void withUserIdSpecification_buildsPredicateComparingUserIdColumnToCurrentUser() {
        userUtils.when(UserUtils::getCurrentUserId).thenReturn("user-1");
        Root<Object> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<Object> userIdPath = mock(Path.class);
        Predicate predicate = mock(Predicate.class);
        when(root.<Object>get(Utils.USER_ID_COLUMN)).thenReturn(userIdPath);
        when(cb.equal(userIdPath, "user-1")).thenReturn(predicate);

        Specification<Object> specification = Utils.withUserIdSpecification();

        assertSame(predicate, specification.toPredicate(root, query, cb));
    }

    @Test
    void isDevMode_returnsTrue_whenDevProfileIsActive() {
        Environment env = mock(Environment.class);
        when(env.getActiveProfiles()).thenReturn(new String[] {"dev"});

        assertTrue(Utils.isDevMode(env));
    }

    @Test
    void isDevMode_returnsFalse_whenDevProfileIsNotActive() {
        Environment env = mock(Environment.class);
        when(env.getActiveProfiles()).thenReturn(new String[] {"prod"});

        assertFalse(Utils.isDevMode(env));
    }

    private record FakeUserOwned(String userId) implements HasUserId {
        @Override
        public String getUserId() {
            return userId;
        }
    }
}
