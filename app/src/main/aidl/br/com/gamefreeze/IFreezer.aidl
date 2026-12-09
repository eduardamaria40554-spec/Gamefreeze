package br.com.gamefreeze;
interface IFreezer {
 boolean freeze(String pkg, int state) = 1;
 boolean restore(String pkg, int state) = 2;
 void heartbeat() = 3;
 void destroy() = 16777114;
}