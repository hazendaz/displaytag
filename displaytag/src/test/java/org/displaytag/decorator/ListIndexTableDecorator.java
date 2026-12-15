/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.decorator;

/**
 * Does nothing. Simply needed to define a concrete class to test getListIndex() and getViewIndex() from the abstract
 * TableDecorator class
 */
public class ListIndexTableDecorator extends TableDecorator {

    /**
     * Instantiates a new list index table decorator.
     */
    public ListIndexTableDecorator() {
    }
    // just subclass TableDecorator
}
