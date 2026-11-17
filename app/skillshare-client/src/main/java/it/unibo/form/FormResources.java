package it.unibo.form;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche dei moduli */
interface FormResources extends ClientBundle{
    FormResources INSTANCE = GWT.create(FormResources.class);

    @Source("form.css")
    TextResource css();
}
