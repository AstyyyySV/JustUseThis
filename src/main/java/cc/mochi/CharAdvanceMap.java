package cc.mochi;

import it.unimi.dsi.fastutil.chars.Char2IntArrayMap;

class CharAdvanceMap extends Char2IntArrayMap {
   CharAdvanceMap() {
      this.put('0', 0);
      this.put('1', 170);
      this.put('2', 43520);
      this.put('3', 43690);
      this.put('4', 11141120);
      this.put('5', 11141290);
      this.put('6', 16755200);
      this.put('7', 11184810);
      this.put('8', 5592405);
      this.put('9', 5592575);
      this.put('A', 5635925);
      this.put('B', 5636095);
      this.put('C', 16733525);
      this.put('D', 16733695);
      this.put('E', 16777045);
      this.put('F', 16777215);
   }
}
