package it.unibo.form;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Mostra gli errori di un modulo, ciascuno accanto al proprio campo.
 * <p>Gli errori non associati a un campo sono mostrati nell'elenco generale del modulo.</p>
 * @param <E> tipo degli errori del modulo
 */
public class FormErrors<E>{
    private final ErrorList generalErrors;
    private final Function<E, FieldSection> fieldOf;
    private final Function<E, String> messageOf;
    /** Campi in cui sono mostrati errori */
    private final Set<FieldSection> invalidFields = new HashSet<>();

    /**
     * @param generalErrors elenco degli errori non associati a un campo
     * @param fieldOf       campo a cui si riferisce l'errore, {@code null} se non è associato a un campo
     * @param messageOf     messaggio da mostrare per l'errore
     */
    public FormErrors(ErrorList generalErrors, Function<E, FieldSection> fieldOf, Function<E, String> messageOf){
        this.generalErrors = generalErrors;
        this.fieldOf = fieldOf;
        this.messageOf = messageOf;
    }

    /**
     * Sostituisce gli errori mostrati con quelli indicati.
     * @param errors gli errori da mostrare
     */
    public void show(List<E> errors){
        clear();
        for (E error : errors){
            String message = messageOf.apply(error);
            FieldSection field = fieldOf.apply(error);
            if (field != null) showError(field, message);
            else generalErrors.show(message);
        }
    }

    /**
     * Mostra un errore che non appartiene al tipo del modulo, ad esempio un controllo solo del client.
     * <p>Viene tolto come gli altri alla successiva chiamata di {@link #show(List)} o {@link #clear()}.</p>
     * @param field   il campo a cui si riferisce l'errore
     * @param message il messaggio da mostrare
     */
    public void showError(FieldSection field, String message){
        field.showError(message);
        invalidFields.add(field);
    }

    /** Toglie tutti gli errori mostrati, nei campi e nell'elenco generale. */
    public void clear(){
        for (FieldSection field : invalidFields)
            field.clearErrors();
        invalidFields.clear();
        generalErrors.clear();
    }
}
