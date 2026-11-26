package it.unibo.exchange;

import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;

/** Risorse stilistiche del modulo di richiesta di scambio */
interface ExchangeResources extends ClientBundle{
    ExchangeResources INSTANCE = GWT.create(ExchangeResources.class);

    @Source("exchange.css")
    TextResource css();
}
