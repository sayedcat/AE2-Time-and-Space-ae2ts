package org.ae2ts.ae2ts.crafting.amount;

public record ChronologyLayout(int width,int height) {
    public static ChronologyLayout fit(int screenWidth,int screenHeight) {
        int h=Math.max(206,Math.min(570,screenHeight-16));
        return new ChronologyLayout(Math.max(220,Math.min(520,Math.min(screenWidth-48,(int)(h*.98)))),h);
    }
    public int gridX(){return 12;}
    public int gridY(){return height<240?102:height<300?116:height<420?112:136;}
    public int rows(){return Math.max(1,Math.min(6,(height-gridY()-116)/20));}
    public int cellHeight(){return Math.max(12,(height-gridY()-116)/rows());}
    public int cellWidth(){return (width-24)/3;}
    public int gridWidth(){return cellWidth()*3;}
    public int gridBottom(){return gridY()+rows()*cellHeight();}
    public int footerY(){return height-80;}
    public int index(double x,double y,int scroll){
        if(x<gridX()||x>=gridX()+gridWidth()||y<gridY()||y>=gridBottom())return -1;
        return ((int)(y-gridY())/cellHeight()+scroll)*3+(int)(x-gridX())/cellWidth();
    }
}
