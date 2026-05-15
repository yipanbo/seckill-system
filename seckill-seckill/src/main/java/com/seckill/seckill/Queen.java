package com.seckill.seckill;

public class Queen {
    //定义棋盘大小，8皇后固定为8
    private static final int SIZE = 16;
    //数组：queen[row] = col 表示第row行的皇后放在第col列
    private static int[] queen = new int[SIZE];
    //统计解法总数
    private static int count = 0;

    public static void main(String[] args){
        //从第0行开始放置皇后
        placeQueen(0);
        System.out.println("8皇后问题总共有 " + count + " 种解法");
    }

    /**
     * 递归放置皇后
     */
    private static void placeQueen(int row){
        //递归终止条件：所有行都放置完成，找到一种解法
        if(row == SIZE){
            count++;
            printSolution();
            return;
        }
        //便利当前行的所有列，尝试放置皇后
        for(int col = 0; col<SIZE; col++){
            //检查当前位置是否合法
            if(isValid(row, col)){
                queen[row] = col; //放置皇后
                placeQueen(row + 1); //递归放置下一行
            }
        }
    }

    /**
     * 检查在（row， col）位置放置皇后是否冲突
     */
    private static boolean isValid(int row, int col){
        //遍历已经放置好皇后的行（0到row-1行）
        for(int i = 0; i<row; i++){
            //1.列冲突：同一列已有皇后
            //2.斜线冲突：行差的绝对值 == 列差的绝对值
            if(queen[i] == col || Math.abs(row - i) == Math.abs(col - queen[i])){
                return false;
            }
        }
        return true;
    }
    
    /**
     * 打印棋盘解法：Q代表皇后，*代表空位
     */
    private static void printSolution(){
        System.out.println("第" + count + "种解法：");
        for(int i=0; i<SIZE; i++){
            for(int j=0; j<SIZE; j++){
                if(queen[i] == j){
                    System.out.print("Q");
                }else{
                    System.out.print("*");
                }
            }
            System.out.println();
        }
        System.out.println("-----------------");
    }
}   