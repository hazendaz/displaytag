/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.tags;

import jakarta.servlet.jsp.JspException;
import jakarta.servlet.jsp.tagext.BodyTag;
import jakarta.servlet.jsp.tagext.BodyTagSupport;
import jakarta.servlet.jsp.tagext.Tag;
import jakarta.servlet.jsp.tagext.TagSupport;

import org.displaytag.exception.TagStructureException;
import org.displaytag.properties.MediaTypeEnum;

/**
 * Adds HTML rows before the generated column headings.
 */
public class TableHeaderTag extends BodyTagSupport {

    /** The serial version uid. */
    private static final long serialVersionUID = 1L;

    /**
     * Instantiates a new table header tag.
     */
    public TableHeaderTag() {
    }

    @Override
    public int doStartTag() throws JspException {
        final TableTag table = this.getTableTag();
        if (table.isFirstIteration()
                && MediaTypeEnum.HTML.equals(this.pageContext.getAttribute(TableTag.PAGE_ATTRIBUTE_MEDIA))) {
            return BodyTag.EVAL_BODY_BUFFERED;
        }
        return Tag.SKIP_BODY;
    }

    @Override
    public int doAfterBody() throws JspException {
        this.getTableTag().getTableModel().addHeaderRows(this.getBodyContent().getString());
        return Tag.SKIP_BODY;
    }

    /**
     * Gets the table tag.
     *
     * @return the table tag
     *
     * @throws TagStructureException
     *             the tag structure exception
     */
    private TableTag getTableTag() throws TagStructureException {
        final TableTag table = (TableTag) TagSupport.findAncestorWithClass(this, TableTag.class);
        if (table == null) {
            throw new TagStructureException(this.getClass(), "header", "table");
        }
        return table;
    }
}
