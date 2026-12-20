package com.aifeed.postservice.dto;

import com.aifeed.postservice.dto.PostResponse.Media;
import com.aifeed.postservice.dto.PostResponse.MediaType;
import com.aifeed.postservice.exception.PostException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PostInputTests {
    @Test
    void mediaOnlyPostNormalizesBlankContentAndMissingCollections() {
        var media = new Media("https://example.org/photo", MediaType.IMAGE, "photo");
        var input = new PostInput("  ", null, List.of(media), null, null, null);
        assertNull(input.content());
        assertEquals(List.of(media), input.media());
        assertTrue(input.hashtags().isEmpty());
        assertTrue(input.mentions().isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ftp://example.org/file", "https:/missing-host", "not a url"})
    void rejectsInvalidMediaUrls(String url) {
        var media = new Media(url, MediaType.VIDEO, null);
        var error = assertThrows(PostException.class,
                () -> new PostInput("text", null, List.of(media), null, null, null));
        assertEquals(PostException.Code.INVALID_REQUEST, error.code());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"#java", "two words", "a\u2003b"})
    void rejectsInvalidHashtags(String tag) {
        var error = assertThrows(PostException.class,
                () -> new PostInput("text", null, null, Collections.singletonList(tag), null, null));
        assertEquals(PostException.Code.INVALID_REQUEST, error.code());
    }

    @Test
    void rejectsNullMention() {
        var error = assertThrows(PostException.class,
                () -> new PostInput("text", null, null, null, Collections.singletonList(null), null));
        assertEquals(PostException.Code.INVALID_REQUEST, error.code());
    }
}
