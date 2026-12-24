import java.io.*;
import java.nio.file.*;
import org.ojalgo.optimisation.*;

/** Standalone backend experiment, never included in the mod. */
public final class JointFlowBackendProbe {
    public static void main(String[] args)throws Exception {
        try(var in=new DataInputStream(Files.newInputStream(Path.of(args[0])))){
            int rows=in.readInt(),cols=in.readInt(),root=in.readInt();
            long[] stock=new long[rows];for(int i=0;i<rows;i++)stock[i]=in.readLong();
            ExpressionsBasedModel.clearPresolvers();
            var model=new ExpressionsBasedModel();model.options.time_abort=12000;model.options.sparse=true;
            var factors=new long[rows];java.util.Arrays.fill(factors,1);
            int[][] indices=new int[cols][];long[][] values=new long[cols][];
            for(int j=0;j<cols;j++){int n=in.readInt();indices[j]=new int[n];values[j]=new long[n];for(int z=0;z<n;z++){int r=in.readInt();long v=in.readLong();indices[j][z]=r;values[j][z]=v;factors[r]=Math.max(factors[r],Math.abs(v));}}
            java.util.Arrays.fill(factors,1);
            var expressions=new Expression[rows];
            for(int i=0;i<rows;i++){
                expressions[i]=model.newExpression("r"+i).lower(i==root?1.0/factors[i]:0);
            }
            for(int j=0;j<cols;j++){
                var v=model.newVariable("p"+j).lower(0).weight(1);
                for(int z=0;z<indices[j].length;z++){int r=indices[j][z];expressions[r].set(v,(double)values[j][z]/factors[r]);}
            }
            for(int i=0;i<rows;i++)if(stock[i]>0){var v=model.newVariable("s"+i).lower(0).upper((double)Math.min(stock[i],1000000000000L)/factors[i]);expressions[i].set(v,1);}
            long start=System.nanoTime();var result=model.minimise();
            System.out.println(result.getState()+" elapsedMs="+(System.nanoTime()-start)/1000000+" objective="+result.getValue());
            try(var out=new DataOutputStream(Files.newOutputStream(Path.of(args[1])))){
                out.writeInt(cols);for(int j=0;j<cols;j++)out.writeDouble(result.doubleValue(j));
            }
            model.dispose();
        }
    }
}
