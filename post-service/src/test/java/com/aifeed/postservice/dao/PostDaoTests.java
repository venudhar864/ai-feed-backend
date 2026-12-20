package com.aifeed.postservice.dao;

import com.aifeed.postservice.dto.PostInput;
import com.aifeed.postservice.dto.PostResponse.Visibility;
import com.aifeed.postservice.entity.PostEntity;
import com.aifeed.postservice.entity.PostOutboxEntity;
import com.aifeed.postservice.entity.PostOutboxEntity.EventType;
import com.aifeed.postservice.repository.PostJpaRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class PostDaoTests {
    private final PostJpaRepository repository = mock(PostJpaRepository.class);
    private final PostDao dao = new PostDao(repository);
    private final UUID id = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();
    private final PostInput input = new PostInput("hello", null, null, null, null, Map.of("source", "web"));

    @Test
    void createDefaultsToPublicAndStoresLinksAndMetadata() {
        dao.create(id, actor, input);

        var post = ArgumentCaptor.forClass(PostEntity.class);
        verify(repository).insert(post.capture());
        assertThat(post.getValue()).extracting("id", "authorId", "content", "visibility")
                .containsExactly(id, actor, "hello", Visibility.PUBLIC);
        verify(repository).insertLinks(id, input);
        verify(repository).upsertMetadata(id, input.metadata());
        assertEvent(EventType.POST_CREATED);
    }

    @Test
    void replaceClearsOldLinksBeforeInsertingAndRemovesOmittedMetadata() {
        var edit = new PostInput("edit", Visibility.PRIVATE, null, null, null, null);
        when(repository.updateOwned(id, actor, "edit", Visibility.PRIVATE)).thenReturn(1);

        assertThat(dao.replace(id, actor, edit)).isTrue();

        var order = inOrder(repository);
        order.verify(repository).clearLinks(id);
        order.verify(repository).insertLinks(id, edit);
        verify(repository).deleteMetadata(id);
        verify(repository, never()).upsertMetadata(any(), any());
        assertEvent(EventType.POST_UPDATED);
    }

    @Test
    void replaceUpsertsSuppliedMetadata() {
        when(repository.updateOwned(id, actor, "hello", null)).thenReturn(1);
        assertThat(dao.replace(id, actor, input)).isTrue();
        verify(repository).upsertMetadata(id, input.metadata());
        verify(repository, never()).deleteMetadata(any());
    }

    @Test
    void rejectedWritesLeaveLinksMetadataAndOutboxUntouched() {
        assertThat(dao.replace(id, actor, input)).isFalse();
        assertThat(dao.delete(id, actor)).isFalse();

        verify(repository).updateOwned(id, actor, "hello", null);
        verify(repository).deleteOwned(eq(id), eq(actor), any(OffsetDateTime.class));
        verifyNoMoreInteractions(repository);
    }

    @Test
    void successfulSoftDeleteEmitsDeleteEvent() {
        when(repository.deleteOwned(eq(id), eq(actor), any(OffsetDateTime.class))).thenReturn(1);
        assertThat(dao.delete(id, actor)).isTrue();
        assertEvent(EventType.POST_DELETED);
    }

    private void assertEvent(EventType type) {
        var event = ArgumentCaptor.forClass(PostOutboxEntity.class);
        verify(repository).event(event.capture());
        assertThat(event.getValue()).extracting("postId", "eventType").containsExactly(id, type);
        var json = new ObjectMapper();
        assertThat(event.getValue()).extracting("payload").satisfies(payload ->
                assertThat(json.readTree((String) payload)).isEqualTo(
                        json.valueToTree(Map.of("postId", id.toString(), "authorId", actor.toString()))));
    }
}
