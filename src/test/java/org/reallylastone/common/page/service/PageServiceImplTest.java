package org.reallylastone.common.page.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reallylastone.common.model.ViewEntity;
import org.reallylastone.common.page.model.DataPage;
import org.reallylastone.common.page.query.QueryPageRequest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

@ExtendWith(MockitoExtension.class)
class PageServiceImplTest {

    private final PageServiceImpl service = new PageServiceImpl();
    @Mock
    private JpaSpecificationExecutor<FakeView> executor;

    @Test
    void getPage_withRsqlAndPageable_wrapsExecutorResultInDataPage() {
        Pageable pageable = PageRequest.of(0, 20);
        FakeView item = new FakeView();
        when(executor.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(item), pageable, 1));

        DataPage<FakeView> result = service.getPage("name==foo", pageable, executor);

        assertEquals(1, result.getContent().size());
        assertEquals(1, result.getTotalElements());
        assertEquals(0, result.getPageNumber());
        assertEquals(20, result.getPageSize());
    }

    @Test
    void getPage_mapsAllDataPageFieldsFromTheUnderlyingPage() {
        Pageable pageable = PageRequest.of(1, 2);
        List<FakeView> content = List.of(new FakeView(), new FakeView());
        when(executor.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(content, pageable, 5));

        DataPage<FakeView> result = service.getPage("name==foo", pageable, executor);

        assertEquals(2, result.getCount());
        assertEquals(5, result.getTotalElements());
        assertEquals(3, result.getTotalPages());
        assertEquals(2, result.getPageSize());
        assertEquals(1, result.getPageNumber());
        assertFalse(result.isFirst());
        assertFalse(result.isLast());
    }

    @Test
    void getPage_withNoMatchingRows_returnsEmptyDataPage() {
        Pageable pageable = PageRequest.of(0, 20);
        when(executor.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        DataPage<FakeView> result = service.getPage("name==foo", pageable, executor);

        assertTrue(result.getContent().isEmpty());
        assertEquals(0, result.getCount());
        assertEquals(0, result.getTotalElements());
        assertTrue(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void getPage_withQueryPageRequest_buildsPageableFromRequestFields() {
        QueryPageRequest request = new QueryPageRequest();
        request.setPageNumber(2);
        request.setPageSize(10);
        when(executor.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(2, 10), 0));

        service.getPage(request, executor);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(executor).findAll(any(Specification.class), pageableCaptor.capture());
        assertEquals(2, pageableCaptor.getValue().getPageNumber());
        assertEquals(10, pageableCaptor.getValue().getPageSize());
    }

    @Test
    void getPage_withCustomizer_appliesCustomizerToEachContentItem() {
        QueryPageRequest request = new QueryPageRequest();
        FakeView item = new FakeView();
        when(executor.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1));

        service.getPage(request, executor, (FakeView view) -> view.setFlag(true));

        assertTrue(item.isFlag());
    }

    @Test
    void getPage_withCustomizer_appliesCustomizerToEveryItemInContent() {
        QueryPageRequest request = new QueryPageRequest();
        FakeView first = new FakeView();
        FakeView second = new FakeView();
        FakeView third = new FakeView();
        when(executor.findAll(any(Specification.class), any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(first, second, third), PageRequest.of(0, 20), 3));

        service.getPage(request, executor, (FakeView view) -> view.setFlag(true));

        assertTrue(first.isFlag());
        assertTrue(second.isFlag());
        assertTrue(third.isFlag());
    }

    @Test
    void getPage_withGivenSpecification_combinesItWithTheRsqlSpecification() {
        QueryPageRequest request = new QueryPageRequest();
        AtomicBoolean extraSpecificationInvoked = new AtomicBoolean(false);
        Specification<FakeView> extraSpecification = (root, query, cb) -> {
            extraSpecificationInvoked.set(true);
            return null;
        };
        when(executor.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        service.getPage(request, executor, extraSpecification);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Specification<FakeView>> specificationCaptor =
                ArgumentCaptor.forClass(Specification.class);
        verify(executor).findAll(specificationCaptor.capture(), any(Pageable.class));
        Root<FakeView> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        specificationCaptor.getValue().toPredicate(root, query, cb);

        assertTrue(extraSpecificationInvoked.get());
    }

    @Test
    void getPage_withSpecificationOnly_leavesContentUnmodified() {
        QueryPageRequest request = new QueryPageRequest();
        FakeView item = new FakeView();
        Specification<FakeView> extraSpecification = (root, query, cb) -> null;
        when(executor.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1));

        service.getPage(request, executor, extraSpecification);

        assertFalse(item.isFlag());
    }

    @Test
    void getPage_withSpecificationAndCustomizer_appliesCustomizerToEachContentItem() {
        QueryPageRequest request = new QueryPageRequest();
        FakeView item = new FakeView();
        Specification<FakeView> extraSpecification = (root, query, cb) -> null;
        when(executor.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1));

        service.getPage(request, executor, extraSpecification,
                (FakeView view) -> view.setFlag(true));

        assertTrue(item.isFlag());
    }

    private static class FakeView implements ViewEntity {
        private boolean flag;

        boolean isFlag() {
            return flag;
        }

        void setFlag(boolean flag) {
            this.flag = flag;
        }
    }
}
