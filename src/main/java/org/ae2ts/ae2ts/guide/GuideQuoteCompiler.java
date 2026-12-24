package org.ae2ts.ae2ts.guide;

import guideme.color.SymbolicColor;
import guideme.compiler.PageCompiler;
import guideme.compiler.tags.BlockTagCompiler;
import guideme.compiler.tags.MdxAttrs;
import guideme.document.block.LytBlockContainer;
import guideme.document.block.LytParagraph;
import guideme.document.block.LytVBox;
import guideme.libs.mdast.mdx.model.MdxJsxElementFields;
import guideme.style.TextAlignment;
import guideme.style.TextStyle;
import java.util.Set;

public final class GuideQuoteCompiler extends BlockTagCompiler {
    @Override public Set<String> getTagNames(){return Set.of("AE2TSQuote");}
    @Override protected void compile(PageCompiler compiler,LytBlockContainer parent,MdxJsxElementFields el){
        var box=new LytVBox();box.setFullWidth(true);box.setGap(4);
        box.setStyle(TextStyle.builder().fontScale(2f).color(SymbolicColor.GRAY).build());
        compiler.compileBlockContext(el.children(),box);
        var author=new LytParagraph();author.setFullWidth(true);
        author.setStyle(TextStyle.builder().alignment(TextAlignment.RIGHT).build());
        author.appendText(MdxAttrs.getString(compiler,parent,el,"author",""));box.append(author);
        parent.append(box);
    }
}
