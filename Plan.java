package local.focuspad;
final class Plan {
 static boolean contains(int now,int from,int to){
  return from<to?now>=from&&now<to:from>to&&(now>=from||now<to);
 }
 static int remaining(int now,int to){return (to-now+1440)%1440;}
 static boolean block(boolean safe,boolean shopping,boolean locked,boolean sleep,boolean known,boolean allowed){
  return !safe && (shopping&&locked || known&&(sleep||!allowed));
 }
}
