package dev.real.climate;

public final class ClimateModelTest {
    public static void main(String[] args) {
        check(ClimateModel.date(0,28).day()==1,"first day");
        check(ClimateModel.date(28*24000L,28).season()==1,"summer boundary");
        check(ClimateModel.date(112*24000L,28).year()==2,"year rollover");
        double prev=ClimateModel.windAngle(123, 5, -8,0);
        for(int day=1;day<365;day++){
            double next=ClimateModel.windAngle(123,5,-8,day*24000L);
            check(Math.abs(Math.IEEEremainder(next-prev,2*Math.PI))<Math.toRadians(30),"wind continuity");
            prev=next;
        }
        boolean wet=false,dry=false;
        for(int day=0;day<365;day++){
            double value=ClimateModel.rain(2,0,0,day*24000L,1,28);
            check(value>=0 && value<=1,"rain bounds");
            wet|=value>0; dry|=value==0;
            check(value==ClimateModel.rain(2,0,0,day*24000L,1,28),"same conditions reproduce");
        }
        check(wet && dry,"fronts create wet and dry days");
        System.out.println("Climate model regression checks passed.");
    }
    private static void check(boolean result,String message){if(!result)throw new AssertionError(message);}
}
