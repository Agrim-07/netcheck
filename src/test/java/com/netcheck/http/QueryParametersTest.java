package com.netcheck.http;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QueryParametersTest {

    @Test
    void readsAndDecodesValues() {
        QueryParameters query = QueryParameters.of(URI.create("/x?bytes=100&name=a%20b&flag"));

        assertEquals(Optional.of("100"), query.get("bytes"));
        assertEquals(Optional.of("a b"), query.get("name"));
        assertEquals(Optional.of(""), query.get("flag"));
    }

    @Test
    void keepsTheFirstOfRepeatedNames() {
        assertEquals(Optional.of("1"), QueryParameters.of(URI.create("/x?a=1&a=2")).get("a"));
    }

    @Test
    void isEmptyWithoutAQuery() {
        assertEquals(Optional.empty(), QueryParameters.of(URI.create("/x")).get("bytes"));
    }
}
