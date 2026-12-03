package it.unibo.author;

import it.unibo.exchange.ExchangeHistoryEvent;
import it.unibo.skill.Tag;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthorServiceImplTest {

    private AuthorManager manager;
    private AuthorServiceImpl service;

    private static final String AUTHOR = "autore";

    @BeforeEach
    void setUp() {
        manager = mock(AuthorManager.class);
        service = new AuthorServiceImpl(manager);
    }

    @Test
    void getAuthorInfo_returnsAuthorProfile()
            throws AuthorException {

        AuthorProfile profile = new AuthorProfile();
        profile.setScore(0.75);

        when(manager.getAuthorInfo(AUTHOR))
                .thenReturn(profile);

        AuthorProfile result = service.getAuthorInfo(AUTHOR);

        assertSame(profile, result);
        assertEquals(0.75, result.getScore(), 0.0001);

        verify(manager).getAuthorInfo(AUTHOR);
    }

    @Test
    void getAuthorInfo_unknownAuthor_propagatesException()
            throws AuthorException {

        when(manager.getAuthorInfo(AUTHOR))
                .thenThrow(new AuthorException(
                        AuthorError.AUTHOR_NOT_FOUND
                ));

        AuthorException thrown = assertThrows(
                AuthorException.class,
                () -> service.getAuthorInfo(AUTHOR)
        );

        assertEquals(
                AuthorError.AUTHOR_NOT_FOUND,
                thrown.getError()
        );
    }

    @Test
    void getExchangeHistory_returnsHistory()
            throws AuthorException {

        List<ExchangeHistoryEvent> history = List.of(
                new ExchangeHistoryEvent(
                        "Lezioni di Java",
                        List.of(new Tag("Inglese"))
                )
        );

        when(manager.getExchangeHistory(AUTHOR))
                .thenReturn(history);

        assertSame(
                history,
                service.getExchangeHistory(AUTHOR)
        );

        verify(manager).getExchangeHistory(AUTHOR);
    }

    @Test
    void getExchangeHistory_noExchanges_returnsEmptyList()
            throws AuthorException {

        when(manager.getExchangeHistory(AUTHOR))
                .thenReturn(List.of());

        assertTrue(
                service.getExchangeHistory(AUTHOR).isEmpty()
        );

        verify(manager).getExchangeHistory(AUTHOR);
    }

    @Test
    void getExchangeHistory_unknownAuthor_propagatesException()
            throws AuthorException {

        when(manager.getExchangeHistory(AUTHOR))
                .thenThrow(new AuthorException(
                        AuthorError.AUTHOR_NOT_FOUND
                ));

        AuthorException thrown = assertThrows(
                AuthorException.class,
                () -> service.getExchangeHistory(AUTHOR)
        );

        assertEquals(
                AuthorError.AUTHOR_NOT_FOUND,
                thrown.getError()
        );
    }
}