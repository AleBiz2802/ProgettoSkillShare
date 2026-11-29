package it.unibo.skill;

import com.google.gwt.user.server.rpc.jakarta.AbstractRemoteServiceServlet;
import it.unibo.profile.AuthError;
import it.unibo.profile.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TagServiceImplTest {
    private static final String EMAIL = "prova@email.it";
    private static final String TEXT = "jav";

    private TagRepository tagRepository;
    private TagServiceImpl tagService;
    private HttpServletRequest request;
    private HttpSession session;

    private static void injectRequest(TagServiceImpl service, HttpServletRequest request) throws Exception {
        ThreadLocal<HttpServletRequest> perThreadRequest = new ThreadLocal<>();
        perThreadRequest.set(request);
        Field field = AbstractRemoteServiceServlet.class.getDeclaredField("perThreadRequest");
        field.setAccessible(true);
        field.set(service, perThreadRequest);
    }

    @BeforeEach
    void setUp() throws Exception {
        tagRepository = mock(TagRepository.class);
        request = mock(HttpServletRequest.class);
        session = mock(HttpSession.class);
        tagService = new TagServiceImpl(tagRepository);
        injectRequest(tagService, request);
    }

    @Test
    void suggest_authenticatedUser_returnsSuggestions() throws AuthException {
        List<Tag> excluded = List.of(new Tag("Python"));
        List<Tag> suggestions = List.of(new Tag("Java"), new Tag("JavaScript"));
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(anyString())).thenReturn(EMAIL);
        when(tagRepository.suggest(TEXT, excluded)).thenReturn(suggestions);

        assertEquals(suggestions, tagService.suggest(TEXT, excluded));
        verify(tagRepository).suggest(TEXT, excluded);
    }

    @Test
    void suggest_noSession_throwsNotAuthException() {
        when(request.getSession(false)).thenReturn(null);
        AuthException notAuthException = assertThrows(AuthException.class, () -> tagService.suggest(TEXT, List.of()));

        assertEquals(AuthError.NOT_AUTHENTICATED, notAuthException.getError());
        verifyNoInteractions(tagRepository);
    }

    @Test
    void listTags_authenticatedUser_returnsAllTags() throws AuthException {
        List<Tag> catalog = List.of(new Tag("Cucina"), new Tag("Inglese"), new Tag("Java"), new Tag("Python"));

        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(anyString())).thenReturn(EMAIL);
        when(tagRepository.listTags()).thenReturn(catalog);

        List<Tag> result = tagService.listTags();

        assertEquals(catalog, result);
        assertInstanceOf(java.util.ArrayList.class, result);

        verify(tagRepository).listTags();
    }

    @Test
    void listTags_noSession_throwsNotAuthenticated() {
        when(request.getSession(false)).thenReturn(null);

        AuthException exception = assertThrows(AuthException.class, () -> tagService.listTags());

        assertEquals(AuthError.NOT_AUTHENTICATED, exception.getError());
        verifyNoInteractions(tagRepository);
    }

    @Test
    void listTags_authenticatedUser_emptyCatalog() throws AuthException {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(anyString())).thenReturn(EMAIL);
        when(tagRepository.listTags()).thenReturn(List.of());

        List<Tag> result = tagService.listTags();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        assertInstanceOf(java.util.ArrayList.class, result);

        verify(tagRepository).listTags();
    }
}
