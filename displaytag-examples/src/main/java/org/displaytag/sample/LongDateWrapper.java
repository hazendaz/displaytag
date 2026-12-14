/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.sample;

import jakarta.servlet.jsp.PageContext;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

import org.displaytag.decorator.DisplaytagColumnDecorator;
import org.displaytag.exception.DecoratorException;
import org.displaytag.properties.MediaTypeEnum;

/**
 * Simple column decorator which formats a date.
 */
public class LongDateWrapper implements DisplaytagColumnDecorator {

    /**
     * FastDateFormat used to format the date object.
     */
    private DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm:ss"); //$NON-NLS-1$

    /**
     * Instantiates a new long date wrapper.
     */
    public LongDateWrapper() {
    }

    /**
     * transform the given object into a String representation. The object is supposed to be a date.
     *
     * @see org.displaytag.decorator.DisplaytagColumnDecorator#decorate(Object, PageContext, MediaTypeEnum)
     */
    @Override
    public Object decorate(final Object columnValue, final PageContext pageContext, final MediaTypeEnum media)
            throws DecoratorException {
        final Date date = (Date) columnValue;
        return this.dateFormatter.format(date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
    }
}
