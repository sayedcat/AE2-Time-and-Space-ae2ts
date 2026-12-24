package org.ae2ts.ae2ts.guide;

import guideme.color.SymbolicColor;
import guideme.compiler.PageCompiler;
import guideme.compiler.tags.FlowTagCompiler;
import guideme.document.block.LytParagraph;
import guideme.document.flow.LytFlowInlineBlock;
import guideme.document.flow.LytFlowParent;
import guideme.libs.mdast.mdx.model.MdxJsxElementFields;
import java.util.Set;

public final class GuideHighlightCompiler extends FlowTagCompiler {
    @Override public Set<String> getTagNames(){return Set.of("AE2TSHighlight");}
    @Override protected void compile(PageCompiler compiler,LytFlowParent parent,MdxJsxElementFields el){
        var text=new LytParagraph();compiler.compileFlowContext(el.children(),text);
        var box=new guideme.document.block.LytVBox();box.setPadding(2);box.setBackgroundColor(SymbolicColor.BLOCKQUOTE_BACKGROUND);box.append(text);
        var inline=new LytFlowInlineBlock();inline.setBlock(box);parent.append(inline);
    }
}
