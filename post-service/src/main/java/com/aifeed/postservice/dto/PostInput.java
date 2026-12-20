package com.aifeed.postservice.dto;

import com.aifeed.postservice.exception.PostException;
import com.aifeed.postservice.dto.PostResponse.Media;
import com.aifeed.postservice.dto.PostResponse.Visibility;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;


public record PostInput(String content, Visibility visibility, List<Media> media,
                 List<String> hashtags, List<UUID> mentions, Map<String, Object> metadata) {
    public PostInput {
        media = media == null ? List.of() : media;
        hashtags = hashtags == null ? List.of() : hashtags;
        mentions = mentions == null ? List.of() : mentions;
        content = content == null || content.isBlank() ? null : content.strip();
        if (content == null && media.isEmpty()) {
            throw badRequest("Supply content or media");
        }
        for (Media item : media) {
            if (item == null || item.type() == null || item.url() == null || !validUrl(item.url())) {
                throw badRequest("Media requires an HTTP(S) URL and type");
            }
        }
        for (String tag : hashtags) {
            if (tag == null || !tag.matches("(?U)[^#\\s]+")) {
                throw badRequest("Hashtags cannot contain # or whitespace");
            }
        }
        if (mentions.stream().anyMatch(java.util.Objects::isNull)) {
            throw badRequest("Mention IDs cannot be null");
        }
    }

    private static boolean validUrl(String value) {
        try {
            URI uri = URI.create(value);
            return uri.getHost() != null && ("https".equalsIgnoreCase(uri.getScheme())
                    || "http".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static PostException badRequest(String reason) {
        return new PostException(PostException.Code.INVALID_REQUEST, reason);
    }
}
